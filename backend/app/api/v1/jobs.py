from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy import or_
from sqlalchemy.orm import Session

from app import deps
from app.config import get_settings
from app.models.job import Job, JobStatus
from app.models.user import User
from app.models.catalog import ServiceCategory
from app.schemas.job import Job as JobSchema, JobProviderInfo
from app.schemas.job import JobCreate, JobUpdateStatus
from app.services.notifications.job_notifications import notify_new_booking_request

router = APIRouter(prefix="/jobs", tags=["jobs"])
settings = get_settings()


def job_to_schema(job: Job, db: Session) -> JobSchema:
    """Convert Job model to schema with embedded provider info."""
    provider = db.query(User).filter(User.id == job.provider_id).first()
    provider_info = None
    if provider:
        provider_info = JobProviderInfo(
            id=provider.public_id,
            name=provider.name or "Mtoa Huduma",
            phone=provider.phone,
            photo_url=provider.avatar_url,
            category=job.title.split(" - ")[0] if job.title else "Huduma"
        )

    return JobSchema(
        id=job.id,
        public_id=job.public_id,
        job_id=f"HB{job.id:06d}",
        customer_id=job.customer_id,
        provider_id=job.provider_id,
        title=job.title,
        description=job.description,
        photos=job.photos or [],
        location_lat=job.location_lat,
        location_lng=job.location_lng,
        scheduled_at=job.scheduled_at,
        status=job.status,
        price_expectation=str(job.price_quote) if job.price_quote else None,
        currency=job.currency,
        created_at=job.created_at,
        updated_at=job.updated_at,
        provider=provider_info
    )


@router.get("/", response_model=list[JobSchema])
def list_jobs(
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """List jobs/bookings where the user is either customer or provider."""
    query = db.query(Job).filter(
        or_(
            Job.customer_id == current_user.id,
            Job.provider_id == current_user.id
        )
    )
    jobs = query.order_by(Job.created_at.desc()).all()
    return [job_to_schema(job, db) for job in jobs]


@router.post("/", response_model=JobSchema, status_code=201)
def create_job(
    payload: JobCreate,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Create a new job/booking request. Any authenticated user can book services."""
    # Look up provider by public_id
    provider = db.query(User).filter(User.public_id == payload.provider_id).first()
    if not provider:
        raise HTTPException(status_code=404, detail="Provider not found")

    # Look up or create category (search by name or slug)
    slug = payload.category.lower().replace(" ", "-")
    category = db.query(ServiceCategory).filter(
        or_(
            ServiceCategory.name_sw == payload.category,
            ServiceCategory.name_en == payload.category,
            ServiceCategory.slug == slug
        )
    ).first()
    if not category:
        # Create a default category if not found
        category = ServiceCategory(
            name_sw=payload.category,
            name_en=payload.category,
            slug=slug
        )
        db.add(category)
        db.flush()

    # Generate title from category and services
    title = payload.title
    if not title:
        if payload.selected_services:
            title = f"{payload.category} - {', '.join(payload.selected_services[:2])}"
        else:
            title = payload.category

    # Parse price expectation to int
    price_quote = None
    if payload.price_expectation:
        try:
            price_quote = int("".join(filter(str.isdigit, payload.price_expectation)))
        except ValueError:
            pass

    job = Job(
        customer_id=current_user.id,
        provider_id=provider.id,
        category_id=category.id,
        title=title,
        description=payload.description,
        photos=payload.photos,
        location_lat=payload.location_lat,
        location_lng=payload.location_lng,
        scheduled_at=payload.scheduled_at,
        price_quote=price_quote,
        commission_rate=settings.commission_rate_default,
    )
    db.add(job)
    db.commit()
    db.refresh(job)

    # Send push notification to provider
    notify_new_booking_request(db, job)

    return job_to_schema(job, db)


@router.get("/{job_id}", response_model=JobSchema)
def get_job(
    job_id: str,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Get a single job by ID. Accepts numeric ID, formatted job_id (HB000001), or public_id."""
    job = None

    # Try public_id first (alphanumeric, 10 chars)
    if len(job_id) == 10 and job_id.isalnum():
        job = db.query(Job).filter(Job.public_id == job_id).first()

    # Handle formatted job_id (HB000001)
    if not job and job_id.startswith("HB"):
        try:
            numeric_id = int(job_id[2:])
            job = db.query(Job).filter(Job.id == numeric_id).first()
        except ValueError:
            pass

    # Handle numeric ID
    if not job:
        try:
            numeric_id = int(job_id)
            job = db.query(Job).filter(Job.id == numeric_id).first()
        except ValueError:
            pass
    if not job:
        raise HTTPException(status_code=404, detail="Job not found")
    if current_user.id not in {job.customer_id, job.provider_id}:
        raise HTTPException(status_code=403, detail="Not allowed")
    return job_to_schema(job, db)


@router.patch("/{job_id}/status", response_model=JobSchema)
def update_status(
    job_id: str,
    payload: JobUpdateStatus,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Update job status with valid state transitions."""
    job = None

    # Try public_id first (alphanumeric, 10 chars)
    if len(job_id) == 10 and job_id.isalnum():
        job = db.query(Job).filter(Job.public_id == job_id).first()

    # Handle formatted job_id (HB000001)
    if not job and job_id.startswith("HB"):
        try:
            numeric_id = int(job_id[2:])
            job = db.query(Job).filter(Job.id == numeric_id).first()
        except ValueError:
            pass

    # Handle numeric ID
    if not job:
        try:
            numeric_id = int(job_id)
            job = db.query(Job).filter(Job.id == numeric_id).first()
        except ValueError:
            pass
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
        return job_to_schema(job, db)

    allowed = valid_transitions.get(job.status, set())
    if payload.status not in allowed:
        raise HTTPException(status_code=400, detail="Invalid transition")

    job.status = payload.status
    db.commit()
    db.refresh(job)
    return job_to_schema(job, db)
