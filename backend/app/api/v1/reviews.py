from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel
from sqlalchemy import func
from sqlalchemy.orm import Session

from app import deps
from app.models.job import Job, JobStatus, Review
from app.models.user import ProviderProfile, User
from app.schemas.job import Review as ReviewSchema
from app.schemas.job import ReviewCreate

router = APIRouter(prefix="/reviews", tags=["reviews"])


class UserReview(BaseModel):
    id: int
    provider_name: str
    provider_category: str
    rating: float
    comment: str | None
    date: str
    service_name: str


@router.get("/my-reviews", response_model=list[UserReview])
def get_my_reviews(
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Get current user's reviews"""
    reviews = db.execute(
        """
        SELECT
            r.id,
            u.name as provider_name,
            sc.name_sw as provider_category,
            r.rating::float,
            r.comment,
            to_char(r.created_at, 'YYYY-MM-DD') as date,
            j.title as service_name
        FROM reviews r
        JOIN jobs j ON r.job_id = j.id
        JOIN users u ON r.reviewee_user_id = u.id
        LEFT JOIN service_categories sc ON j.category_id = sc.id
        WHERE r.reviewer_user_id = :user_id
        ORDER BY r.created_at DESC
        """,
        {"user_id": current_user.id}
    ).mappings().all()

    return [
        UserReview(
            id=r["id"],
            provider_name=r["provider_name"],
            provider_category=r["provider_category"] or "Huduma",
            rating=float(r["rating"]),
            comment=r["comment"],
            date=r["date"],
            service_name=r["service_name"],
        )
        for r in reviews
    ]


@router.get("/provider/{provider_id}", response_model=list[ReviewSchema])
def list_reviews(provider_id: int, db: Session = Depends(deps.get_db_session)):
    return (
        db.query(Review)
        .filter(Review.reviewee_user_id == provider_id)
        .order_by(Review.created_at.desc())
        .all()
    )


@router.post("/", response_model=ReviewSchema, status_code=201)
def create_review(
    payload: ReviewCreate,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    job = db.query(Job).filter(Job.id == payload.job_id).first()
    if not job:
        raise HTTPException(status_code=404, detail="Job not found")

    if job.status != JobStatus.COMPLETED:
        raise HTTPException(status_code=400, detail="Complete job before leaving review")

    if current_user.id not in {job.customer_id, job.provider_id}:
        raise HTTPException(status_code=403, detail="Not allowed")

    review = Review(
        job_id=payload.job_id,
        reviewer_user_id=current_user.id,
        reviewee_user_id=payload.reviewee_user_id,
        rating=payload.rating,
        comment=payload.comment,
    )
    db.add(review)
    db.commit()
    db.refresh(review)

    avg = (
        db.query(func.avg(Review.rating))
        .filter(Review.reviewee_user_id == payload.reviewee_user_id)
        .scalar()
    )
    profile = (
        db.query(ProviderProfile)
        .filter(ProviderProfile.user_id == payload.reviewee_user_id)
        .first()
    )
    if profile:
        profile.avg_rating = int(avg or 0)
        profile.jobs_completed = profile.jobs_completed + 1
        db.commit()

    return review
