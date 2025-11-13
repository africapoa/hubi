from datetime import datetime, timedelta
from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy import func
from sqlalchemy.orm import Session

from app import deps
from app.models.job import Job, JobStatus, Review
from app.models.user import User, UserRole
from app.schemas.provider import (
    ProviderStats,
    BookingRequestResponse,
    AcceptRejectBookingRequest,
    AcceptRejectBookingResponse
)

router = APIRouter(prefix="/provider", tags=["provider_dashboard"])


@router.get("/stats", response_model=ProviderStats)
def get_provider_stats(
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Get provider dashboard statistics"""
    if current_user.role != UserRole.PROVIDER:
        raise HTTPException(status_code=403, detail="Only providers can access this endpoint")

    # Get today's date range
    today_start = datetime.now().replace(hour=0, minute=0, second=0, microsecond=0)
    today_end = today_start + timedelta(days=1)

    # Get month's date range
    month_start = datetime.now().replace(day=1, hour=0, minute=0, second=0, microsecond=0)

    # Earnings today (completed jobs) - using updated_at as proxy for completion time
    earnings_today = db.query(func.coalesce(func.sum(Job.price_quote), 0)).filter(
        Job.provider_id == current_user.id,
        Job.status == JobStatus.COMPLETED,
        Job.updated_at >= today_start,
        Job.updated_at < today_end
    ).scalar() or 0.0

    # Earnings this month
    earnings_month = db.query(func.coalesce(func.sum(Job.price_quote), 0)).filter(
        Job.provider_id == current_user.id,
        Job.status == JobStatus.COMPLETED,
        Job.updated_at >= month_start
    ).scalar() or 0.0

    # Active jobs (accepted or in progress)
    active_jobs = db.query(func.count(Job.id)).filter(
        Job.provider_id == current_user.id,
        Job.status.in_([JobStatus.ACCEPTED, JobStatus.IN_PROGRESS])
    ).scalar() or 0

    # Completed jobs (all time)
    completed_jobs = db.query(func.count(Job.id)).filter(
        Job.provider_id == current_user.id,
        Job.status == JobStatus.COMPLETED
    ).scalar() or 0

    # Average rating
    rating_data = db.query(
        func.avg(Review.rating).label('avg_rating'),
        func.count(Review.id).label('total_reviews')
    ).filter(
        Review.reviewee_user_id == current_user.id
    ).first()

    avg_rating = float(rating_data.avg_rating) if rating_data.avg_rating else 0.0
    total_reviews = rating_data.total_reviews or 0

    # Pending requests
    pending_requests = db.query(func.count(Job.id)).filter(
        Job.provider_id == current_user.id,
        Job.status == JobStatus.REQUESTED
    ).scalar() or 0

    return ProviderStats(
        earnings_today=earnings_today,
        earnings_month=earnings_month,
        active_jobs=active_jobs,
        completed_jobs=completed_jobs,
        rating=avg_rating,
        total_reviews=total_reviews,
        pending_requests=pending_requests
    )


@router.get("/booking-requests", response_model=list[BookingRequestResponse])
def get_booking_requests(
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Get pending booking requests for provider"""
    if current_user.role != UserRole.PROVIDER:
        raise HTTPException(status_code=403, detail="Only providers can access this endpoint")

    # Get all requested jobs for this provider
    jobs = db.query(Job).filter(
        Job.provider_id == current_user.id,
        Job.status == JobStatus.REQUESTED
    ).order_by(Job.scheduled_at.asc()).all()

    response = []
    for job in jobs:
        # Calculate distance (placeholder - would use actual geolocation)
        distance_km = 2.5  # TODO: Calculate actual distance

        # TODO: Parse subservices from job.description or a dedicated field
        # For now, provide example subservices based on job title
        subservices = []
        title_lower = job.title.lower()
        if "usafi" in title_lower or "clean" in title_lower or "safisha" in title_lower:
            subservices = ["Kusafisha chumba", "Kusafisha vyombo", "Kusafisha mabavu"]
        elif "umeme" in title_lower or "electric" in title_lower or "marekebisho" in title_lower:
            subservices = ["Marekebisho ya sockets", "Ukarabati wa waya"]
        elif "ujenzi" in title_lower or "jenga" in title_lower or "construction" in title_lower:
            subservices = ["Kujenga ukuta", "Kusawazisha", "Kuchora"]

        # Use customer name or generate a varied placeholder name
        customer_name = job.customer.name if job.customer.name and job.customer.name != f"User {job.customer_id}" else f"Mteja {job.customer_id}"

        response.append(BookingRequestResponse(
            job_id=job.id,
            customer_id=job.customer_id,
            customer_name=customer_name,
            service=job.title,
            description=job.description,
            subservices=subservices if subservices else None,
            scheduled_date=job.scheduled_at.date().isoformat() if job.scheduled_at else None,
            scheduled_time=job.scheduled_at.time().strftime("%H:%M") if job.scheduled_at else None,
            location_lat=job.location_lat,
            location_lng=job.location_lng,
            price=job.price_quote,
            distance_km=distance_km,
            created_at=job.created_at.isoformat()
        ))

    return response


@router.post("/booking-requests/{job_id}/accept", response_model=AcceptRejectBookingResponse)
def accept_booking_request(
    job_id: int,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Accept a booking request"""
    if current_user.role != UserRole.PROVIDER:
        raise HTTPException(status_code=403, detail="Only providers can accept bookings")

    job = db.query(Job).filter(Job.id == job_id).first()
    if not job:
        raise HTTPException(status_code=404, detail="Job not found")

    if job.provider_id != current_user.id:
        raise HTTPException(status_code=403, detail="Not your booking request")

    if job.status != JobStatus.REQUESTED:
        raise HTTPException(status_code=400, detail="Job is not in requested status")

    job.status = JobStatus.ACCEPTED
    db.commit()
    db.refresh(job)

    return AcceptRejectBookingResponse(
        success=True,
        message="Booking request accepted successfully",
        job_id=job.id,
        new_status=job.status.value
    )


@router.post("/booking-requests/{job_id}/reject", response_model=AcceptRejectBookingResponse)
def reject_booking_request(
    job_id: int,
    payload: AcceptRejectBookingRequest,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Reject a booking request"""
    if current_user.role != UserRole.PROVIDER:
        raise HTTPException(status_code=403, detail="Only providers can reject bookings")

    job = db.query(Job).filter(Job.id == job_id).first()
    if not job:
        raise HTTPException(status_code=404, detail="Job not found")

    if job.provider_id != current_user.id:
        raise HTTPException(status_code=403, detail="Not your booking request")

    if job.status != JobStatus.REQUESTED:
        raise HTTPException(status_code=400, detail="Job is not in requested status")

    job.status = JobStatus.CANCELLED
    # Store rejection reason if provided
    if payload and payload.reason:
        job.cancellation_reason = payload.reason

    db.commit()
    db.refresh(job)

    return AcceptRejectBookingResponse(
        success=True,
        message="Booking request rejected",
        job_id=job.id,
        new_status=job.status.value
    )
