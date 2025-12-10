from datetime import datetime, timedelta
from math import radians, sin, cos, sqrt, atan2
from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy import func
from sqlalchemy.orm import Session

from app import deps
from app.config import to_full_url
from app.models.job import Job, JobStatus, PaymentStatus, Review, JobItem, JobItemStatus
from app.models.user import User, UserRole
from app.schemas.provider import (
    ProviderStats,
    BookingRequestResponse,
    AcceptRejectBookingRequest,
    AcceptRejectBookingResponse,
    ProviderJobResponse,
    ProviderJobItemResponse,
    UpdateJobStatusRequest,
    UpdateJobStatusResponse,
    ConfirmPaymentResponse,
    SubmitReviewRequest,
    SubmitReviewResponse,
    EnRouteRequest,
    EnRouteResponse,
    ArrivedResponse,
    UpdateJobItemStatusRequest,
    UpdateJobItemStatusResponse,
)
from app.services.notifications.job_notifications import notify_job_status_change, notify_job_item_updated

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

    # Active jobs (accepted, en_route, arrived, or in_progress)
    active_jobs = db.query(func.count(Job.id)).filter(
        Job.provider_id == current_user.id,
        Job.status.in_([JobStatus.ACCEPTED, JobStatus.EN_ROUTE, JobStatus.ARRIVED, JobStatus.IN_PROGRESS])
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

    old_status = job.status
    job.status = JobStatus.ACCEPTED
    db.commit()
    db.refresh(job)

    # Send notification to customer
    notify_job_status_change(db, job, old_status, job.status, current_user)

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

    old_status = job.status
    job.status = JobStatus.CANCELLED
    # Store rejection reason if provided
    if payload and payload.reason:
        job.cancellation_reason = payload.reason

    db.commit()
    db.refresh(job)

    # Send notification to customer
    notify_job_status_change(db, job, old_status, job.status, current_user)

    return AcceptRejectBookingResponse(
        success=True,
        message="Booking request rejected",
        job_id=job.id,
        new_status=job.status.value
    )


@router.get("/jobs", response_model=list[ProviderJobResponse])
def get_provider_jobs(
    status: str = None,  # Optional filter: "accepted", "in_progress", "completed", "all"
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Get provider's jobs (accepted, in_progress, completed)"""
    if current_user.role != UserRole.PROVIDER:
        raise HTTPException(status_code=403, detail="Only providers can access this endpoint")

    # Build query for provider's jobs
    query = db.query(Job).filter(Job.provider_id == current_user.id)

    # Filter by status if specified
    if status == "all":
        # Show all jobs including requested, accepted, en_route, arrived, in_progress, provider_completed, client_confirmed, completed
        pass  # No filter - return all jobs
    elif status == "active":
        # Active = accepted, en_route, arrived, in_progress, provider_completed, or client_confirmed
        query = query.filter(Job.status.in_([
            JobStatus.ACCEPTED, JobStatus.EN_ROUTE, JobStatus.ARRIVED,
            JobStatus.IN_PROGRESS, JobStatus.PROVIDER_COMPLETED, JobStatus.CLIENT_CONFIRMED
        ]))
    elif status == "accepted":
        query = query.filter(Job.status == JobStatus.ACCEPTED)
    elif status == "in_progress":
        query = query.filter(Job.status == JobStatus.IN_PROGRESS)
    elif status == "completed":
        query = query.filter(Job.status == JobStatus.COMPLETED)
    elif status == "requested":
        query = query.filter(Job.status == JobStatus.REQUESTED)
    elif status == "en_route":
        query = query.filter(Job.status == JobStatus.EN_ROUTE)
    elif status == "arrived":
        query = query.filter(Job.status == JobStatus.ARRIVED)
    else:
        # Default: show active jobs (accepted, en_route, arrived, in_progress, provider_completed, client_confirmed)
        query = query.filter(Job.status.in_([
            JobStatus.ACCEPTED, JobStatus.EN_ROUTE, JobStatus.ARRIVED,
            JobStatus.IN_PROGRESS, JobStatus.PROVIDER_COMPLETED, JobStatus.CLIENT_CONFIRMED
        ]))

    jobs = query.order_by(Job.scheduled_at.asc()).all()

    response = []
    for job in jobs:
        customer_name = job.customer.name if job.customer.name else f"Mteja {job.customer_id}"
        customer_phone = job.customer.phone if job.customer else None

        # Check if provider has already reviewed this customer
        has_reviewed = db.query(Review).filter(
            Review.job_id == job.id,
            Review.reviewer_user_id == current_user.id
        ).first() is not None

        # Convert job items to response format
        job_items = [
            ProviderJobItemResponse(
                id=item.id,
                name=item.name,
                price=item.price or 0,
                status=item.status.value if item.status else "pending",
                completed_at=item.completed_at.isoformat() if item.completed_at else None
            )
            for item in (job.items or [])
        ]

        response.append(ProviderJobResponse(
            job_id=job.id,
            public_id=job.public_id,
            customer_id=job.customer_id,
            customer_name=customer_name,
            customer_phone=customer_phone,
            customer_photo=to_full_url(job.customer.avatar_url) if job.customer else None,
            service=job.title,
            description=job.description,
            scheduled_date=job.scheduled_at.date().isoformat() if job.scheduled_at else None,
            scheduled_time=job.scheduled_at.time().strftime("%H:%M") if job.scheduled_at else None,
            location_lat=job.location_lat,
            location_lng=job.location_lng,
            price=job.price_quote or 0,
            status=job.status.value,
            created_at=job.created_at.isoformat(),
            updated_at=job.updated_at.isoformat() if job.updated_at else None,
            platform_fee=job.platform_fee or 0,
            platform_fee_status=job.platform_fee_status.value if job.platform_fee_status else "pending",
            has_reviewed=has_reviewed,
            en_route_at=job.en_route_at.isoformat() if job.en_route_at else None,
            arrived_at=job.arrived_at.isoformat() if job.arrived_at else None,
            service_model=job.service_model or "home_visit",
            items=job_items
        ))

    return response


@router.patch("/jobs/{job_id}/status", response_model=UpdateJobStatusResponse)
def update_job_status(
    job_id: int,
    payload: UpdateJobStatusRequest,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Update job status (provider can move: accepted->in_progress->provider_completed)"""
    if current_user.role != UserRole.PROVIDER:
        raise HTTPException(status_code=403, detail="Only providers can update job status")

    job = db.query(Job).filter(Job.id == job_id).first()
    if not job:
        raise HTTPException(status_code=404, detail="Job not found")

    if job.provider_id != current_user.id:
        raise HTTPException(status_code=403, detail="Not your job")

    # Validate status transition
    new_status = payload.status.lower()
    current_status = job.status

    # Valid status transitions for provider
    # Note: EN_ROUTE and ARRIVED are handled by dedicated endpoints
    valid_transitions = {
        JobStatus.ACCEPTED: [JobStatus.EN_ROUTE, JobStatus.IN_PROGRESS, JobStatus.CANCELLED],
        JobStatus.EN_ROUTE: [JobStatus.ARRIVED, JobStatus.CANCELLED],
        JobStatus.ARRIVED: [JobStatus.IN_PROGRESS, JobStatus.CANCELLED],
        JobStatus.IN_PROGRESS: [JobStatus.PROVIDER_COMPLETED, JobStatus.CANCELLED],
    }

    # Parse new status
    try:
        target_status = JobStatus(new_status)
    except ValueError:
        raise HTTPException(status_code=400, detail=f"Invalid status: {new_status}")

    if current_status not in valid_transitions:
        raise HTTPException(status_code=400, detail=f"Cannot update job in {current_status.value} status")

    if target_status not in valid_transitions[current_status]:
        raise HTTPException(
            status_code=400,
            detail=f"Invalid transition: {current_status.value} -> {new_status}"
        )

    old_status = job.status
    job.status = target_status
    db.commit()
    db.refresh(job)

    # Send notification to customer
    notify_job_status_change(db, job, old_status, job.status, current_user)

    status_messages = {
        JobStatus.IN_PROGRESS: "Job started successfully",
        JobStatus.PROVIDER_COMPLETED: "Job marked complete - waiting for client confirmation",
        JobStatus.CANCELLED: "Job cancelled",
    }

    return UpdateJobStatusResponse(
        success=True,
        message=status_messages.get(target_status, "Status updated"),
        job_id=job.id,
        new_status=job.status.value
    )


@router.post("/jobs/{job_id}/confirm-payment", response_model=ConfirmPaymentResponse)
def confirm_payment_received(
    job_id: int,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """
    Provider confirms they received payment from customer.
    This moves the job from CLIENT_CONFIRMED to COMPLETED.
    """
    if current_user.role != UserRole.PROVIDER:
        raise HTTPException(status_code=403, detail="Only providers can confirm payments")

    job = db.query(Job).filter(Job.id == job_id).first()
    if not job:
        raise HTTPException(status_code=404, detail="Job not found")

    if job.provider_id != current_user.id:
        raise HTTPException(status_code=403, detail="Not your job")

    # Job must be in CLIENT_CONFIRMED status (client has confirmed work done)
    if job.status != JobStatus.CLIENT_CONFIRMED:
        if job.status == JobStatus.COMPLETED:
            raise HTTPException(status_code=400, detail="Payment already confirmed")
        raise HTTPException(
            status_code=400,
            detail=f"Client must confirm job completion first. Current status: {job.status.value}"
        )

    # Update payment status and move to COMPLETED
    old_status = job.status
    job.platform_fee_status = PaymentStatus.PAID
    job.status = JobStatus.COMPLETED
    db.commit()
    db.refresh(job)

    # Notify customer that job is fully completed
    notify_job_status_change(db, job, old_status, job.status, current_user)

    return ConfirmPaymentResponse(
        success=True,
        message="Malipo yamethibitishwa. Kazi imekamilika!",
        job_id=job.id,
        platform_fee_status=job.platform_fee_status.value
    )


@router.post("/jobs/{job_id}/review", response_model=SubmitReviewResponse)
def submit_review_as_provider(
    job_id: int,
    payload: SubmitReviewRequest,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Provider submits a review for the customer."""
    if current_user.role != UserRole.PROVIDER:
        raise HTTPException(status_code=403, detail="Only providers can use this endpoint")

    job = db.query(Job).filter(Job.id == job_id).first()
    if not job:
        raise HTTPException(status_code=404, detail="Job not found")

    if job.provider_id != current_user.id:
        raise HTTPException(status_code=403, detail="Not your job")

    if job.status != JobStatus.COMPLETED:
        raise HTTPException(status_code=400, detail="Job must be completed first")

    # Check if already reviewed
    existing = db.query(Review).filter(
        Review.job_id == job.id,
        Review.reviewer_user_id == current_user.id
    ).first()
    if existing:
        raise HTTPException(status_code=400, detail="You already reviewed this customer")

    # Validate rating
    if payload.rating < 1 or payload.rating > 5:
        raise HTTPException(status_code=400, detail="Rating must be 1-5")

    # Create review (provider reviewing customer)
    review = Review(
        job_id=job.id,
        reviewer_user_id=current_user.id,
        reviewee_user_id=job.customer_id,
        rating=payload.rating,
        comment=payload.comment
    )
    db.add(review)
    db.commit()
    db.refresh(review)

    return SubmitReviewResponse(
        success=True,
        message="Ukadiriaji umehifadhiwa. Asante!",
        review_id=review.id
    )


def haversine_distance(lat1: float, lng1: float, lat2: float, lng2: float) -> float:
    """Calculate distance between two points in km using Haversine formula."""
    R = 6371  # Earth's radius in km

    lat1_rad = radians(lat1)
    lat2_rad = radians(lat2)
    delta_lat = radians(lat2 - lat1)
    delta_lng = radians(lng2 - lng1)

    a = sin(delta_lat / 2) ** 2 + cos(lat1_rad) * cos(lat2_rad) * sin(delta_lng / 2) ** 2
    c = 2 * atan2(sqrt(a), sqrt(1 - a))

    return R * c


@router.post("/jobs/{job_id}/en-route", response_model=EnRouteResponse)
def mark_job_en_route(
    job_id: int,
    payload: EnRouteRequest = None,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Mark job as en route - provider has started traveling to customer."""
    if current_user.role != UserRole.PROVIDER:
        raise HTTPException(status_code=403, detail="Only providers can mark jobs en route")

    job = db.query(Job).filter(Job.id == job_id).first()
    if not job:
        raise HTTPException(status_code=404, detail="Job not found")

    if job.provider_id != current_user.id:
        raise HTTPException(status_code=403, detail="Not your job")

    # Validate status transition: ACCEPTED -> EN_ROUTE
    if job.status != JobStatus.ACCEPTED:
        raise HTTPException(
            status_code=400,
            detail=f"Cannot start journey for job in {job.status.value} status. Job must be accepted first."
        )

    old_status = job.status
    job.status = JobStatus.EN_ROUTE
    job.en_route_at = datetime.utcnow()

    # Store traveler location if provided
    if payload and payload.lat and payload.lng:
        job.traveler_lat = str(payload.lat)
        job.traveler_lng = str(payload.lng)

    db.commit()
    db.refresh(job)

    # Calculate distance to destination
    distance_km = None
    if payload and payload.lat and payload.lng and job.location_lat and job.location_lng:
        try:
            distance_km = round(haversine_distance(
                payload.lat, payload.lng,
                float(job.location_lat), float(job.location_lng)
            ), 1)
        except (ValueError, TypeError):
            pass

    # Send notification to customer
    notify_job_status_change(db, job, old_status, job.status, current_user)

    return EnRouteResponse(
        success=True,
        message="Safari imeanza",
        job_id=job.id,
        new_status=job.status.value,
        distance_km=distance_km
    )


@router.post("/jobs/{job_id}/arrived", response_model=ArrivedResponse)
def mark_job_arrived(
    job_id: int,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Mark job as arrived - provider has arrived at customer location."""
    if current_user.role != UserRole.PROVIDER:
        raise HTTPException(status_code=403, detail="Only providers can mark jobs as arrived")

    job = db.query(Job).filter(Job.id == job_id).first()
    if not job:
        raise HTTPException(status_code=404, detail="Job not found")

    if job.provider_id != current_user.id:
        raise HTTPException(status_code=403, detail="Not your job")

    # Validate status transition: EN_ROUTE -> ARRIVED
    if job.status != JobStatus.EN_ROUTE:
        raise HTTPException(
            status_code=400,
            detail=f"Cannot mark arrived for job in {job.status.value} status. Must be en route first."
        )

    old_status = job.status
    job.status = JobStatus.ARRIVED
    job.arrived_at = datetime.utcnow()

    db.commit()
    db.refresh(job)

    # Send notification to customer
    notify_job_status_change(db, job, old_status, job.status, current_user)

    return ArrivedResponse(
        success=True,
        message="Umefika - anza kazi",
        job_id=job.id,
        new_status=job.status.value
    )


@router.patch("/jobs/{job_id}/items/{item_id}/status", response_model=UpdateJobItemStatusResponse)
def update_job_item_status(
    job_id: int,
    item_id: int,
    payload: UpdateJobItemStatusRequest,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Update a job item's status (provider can mark items as in_progress or completed)."""
    if current_user.role != UserRole.PROVIDER:
        raise HTTPException(status_code=403, detail="Only providers can update job items")

    job = db.query(Job).filter(Job.id == job_id).first()
    if not job:
        raise HTTPException(status_code=404, detail="Job not found")

    if job.provider_id != current_user.id:
        raise HTTPException(status_code=403, detail="Not your job")

    # Job must be in progress to update items
    if job.status not in [JobStatus.IN_PROGRESS, JobStatus.ARRIVED]:
        raise HTTPException(
            status_code=400,
            detail=f"Cannot update items for job in {job.status.value} status"
        )

    # Find the item
    item = db.query(JobItem).filter(
        JobItem.id == item_id,
        JobItem.job_id == job_id
    ).first()
    if not item:
        raise HTTPException(status_code=404, detail="Job item not found")

    # Validate new status
    new_status_str = payload.status.lower()
    try:
        new_status = JobItemStatus(new_status_str)
    except ValueError:
        raise HTTPException(status_code=400, detail=f"Invalid status: {new_status_str}")

    # Update item status
    item.status = new_status
    if new_status == JobItemStatus.COMPLETED:
        item.completed_at = datetime.utcnow()

    db.commit()
    db.refresh(item)

    # Notify customer of item progress update
    notify_job_item_updated(db, job, item.id, item.name, new_status.value)

    status_messages = {
        JobItemStatus.PENDING: "Huduma imebadilishwa kuwa haijafanywa",
        JobItemStatus.IN_PROGRESS: "Huduma inaendelea",
        JobItemStatus.COMPLETED: "Huduma imekamilika",
    }

    return UpdateJobItemStatusResponse(
        success=True,
        message=status_messages.get(new_status, "Status updated"),
        item_id=item.id,
        new_status=item.status.value
    )
