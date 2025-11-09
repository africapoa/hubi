from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy.orm import Session

from app import deps
from app.config import get_settings
from app.models.job import Job, JobStatus
from app.models.user import User, UserRole
from app.schemas.job import Job as JobSchema
from app.schemas.job import JobCreate, JobUpdateStatus

router = APIRouter(prefix="/jobs", tags=["jobs"])
settings = get_settings()


@router.get("/", response_model=list[JobSchema])
def list_jobs(
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    query = db.query(Job)
    if current_user.role == UserRole.PROVIDER:
        query = query.filter(Job.provider_id == current_user.id)
    else:
        query = query.filter(Job.customer_id == current_user.id)
    return query.order_by(Job.created_at.desc()).all()


@router.post("/", response_model=JobSchema, status_code=201)
def create_job(
    payload: JobCreate,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    if current_user.role != UserRole.CUSTOMER:
        raise HTTPException(status_code=403, detail="Only customers can create jobs")

    job = Job(
        customer_id=current_user.id,
        provider_id=payload.provider_id,
        category_id=payload.category_id,
        title=payload.title,
        description=payload.description,
        photos=payload.photos,
        location_lat=payload.location_lat,
        location_lng=payload.location_lng,
        scheduled_at=payload.scheduled_at,
        price_quote=payload.price_quote,
        commission_rate=settings.commission_rate_default,
    )
    db.add(job)
    db.commit()
    db.refresh(job)
    return job


@router.get("/{job_id}", response_model=JobSchema)
def get_job(
    job_id: int,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    job = db.query(Job).filter(Job.id == job_id).first()
    if not job:
        raise HTTPException(status_code=404, detail="Job not found")
    if current_user.id not in {job.customer_id, job.provider_id}:
        raise HTTPException(status_code=403, detail="Not allowed")
    return job


@router.patch("/{job_id}/status", response_model=JobSchema)
def update_status(
    job_id: int,
    payload: JobUpdateStatus,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    job = db.query(Job).filter(Job.id == job_id).first()
    if not job:
        raise HTTPException(status_code=404, detail="Job not found")

    if current_user.id not in {job.customer_id, job.provider_id}:
        raise HTTPException(status_code=403, detail="Not allowed")

    valid_transitions = {
        JobStatus.REQUESTED: {JobStatus.ACCEPTED, JobStatus.CANCELLED},
        JobStatus.ACCEPTED: {JobStatus.IN_PROGRESS, JobStatus.CANCELLED},
        JobStatus.IN_PROGRESS: {JobStatus.COMPLETED, JobStatus.CANCELLED},
    }

    if job.status == payload.status:
        return job

    allowed = valid_transitions.get(job.status, set())
    if payload.status not in allowed:
        raise HTTPException(status_code=400, detail="Invalid transition")

    job.status = payload.status
    db.commit()
    db.refresh(job)
    return job
