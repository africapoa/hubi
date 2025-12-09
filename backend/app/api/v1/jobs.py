from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy import or_
from sqlalchemy.orm import Session

from datetime import datetime

from app import deps
from app.config import get_settings
from app.models.job import Job, JobStatus, PaymentMethod, Review, JobItem
from app.models.user import User
from app.models.catalog import ServiceCategory
from app.schemas.job import Job as JobSchema, JobProviderInfo, JobItemSchema, SelectedServiceItem
from app.schemas.job import JobCreate, JobUpdateStatus, ClientConfirmRequest, ClientConfirmResponse
from app.schemas.provider import SubmitReviewRequest, SubmitReviewResponse
from app.services.notifications.job_notifications import notify_new_booking_request, notify_job_completed_for_client, notify_client_confirmed, notify_job_status_change
from app.services.payments import PaymentService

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

    # Convert job items to schema
    items = [JobItemSchema.model_validate(item) for item in (job.items or [])]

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
        provider=provider_info,
        # Payment fields
        payment_method=job.payment_method.value if job.payment_method else "cash",
        platform_fee=job.platform_fee or 0,
        platform_fee_status=job.platform_fee_status.value if job.platform_fee_status else "pending",
        provider_payment_status=job.provider_payment_status.value if job.provider_payment_status else "pending",
        # Client confirmation fields
        client_confirmed_at=job.client_confirmed_at,
        provider_completed_at=job.provider_completed_at,
        # Job items
        items=items,
        # Service model
        service_model=job.service_model or "home_visit",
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

    # Parse selected services (handle both old format: list of strings and new format: list of objects)
    service_items = []
    service_names = []
    if payload.selected_services:
        for item in payload.selected_services:
            if isinstance(item, str):
                # Old format: just a name string
                service_items.append({"name": item, "price": 0})
                service_names.append(item)
            elif isinstance(item, SelectedServiceItem):
                # New format: object with name and price
                service_items.append({"name": item.name, "price": item.price})
                service_names.append(item.name)
            elif isinstance(item, dict):
                # Dict format (from JSON)
                service_items.append({"name": item.get("name", ""), "price": item.get("price", 0)})
                service_names.append(item.get("name", ""))

    # Generate title from category and services
    title = payload.title
    if not title:
        if service_names:
            title = f"{payload.category} - {', '.join(service_names[:2])}"
        else:
            title = payload.category

    # Parse price expectation to int
    price_quote = None
    if payload.price_expectation:
        try:
            price_quote = int("".join(filter(str.isdigit, payload.price_expectation)))
        except ValueError:
            pass

    # Parse payment method
    payment_method = PaymentMethod.CASH
    if payload.payment_method == "mobile_money":
        payment_method = PaymentMethod.MOBILE_MONEY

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
        service_model=payload.service_model,
    )
    db.add(job)
    db.flush()  # Get job ID before setting payment details and adding items

    # Create job items from selected services
    for svc in service_items:
        job_item = JobItem(
            job_id=job.id,
            name=svc["name"],
            price=svc["price"]
        )
        db.add(job_item)

    # Set payment method and calculate platform fee
    payment_service = PaymentService(db)
    payment_service.set_job_payment_details(
        job=job,
        payment_method=payment_method,
        job_price=price_quote or 0
    )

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

    # Valid transitions differ based on service model
    # For home_visit: provider marks EN_ROUTE -> ARRIVED
    # For at_location: customer marks EN_ROUTE, provider marks ARRIVED
    valid_transitions = {
        JobStatus.REQUESTED: {JobStatus.ACCEPTED, JobStatus.CANCELLED},
        JobStatus.ACCEPTED: {JobStatus.EN_ROUTE, JobStatus.IN_PROGRESS, JobStatus.CANCELLED},
        JobStatus.EN_ROUTE: {JobStatus.ARRIVED, JobStatus.CANCELLED},
        JobStatus.ARRIVED: {JobStatus.IN_PROGRESS, JobStatus.CANCELLED},
        JobStatus.IN_PROGRESS: {JobStatus.PROVIDER_COMPLETED, JobStatus.CANCELLED},
        JobStatus.PROVIDER_COMPLETED: {JobStatus.COMPLETED, JobStatus.DISPUTED},
    }

    if job.status == payload.status:
        return job_to_schema(job, db)

    allowed = valid_transitions.get(job.status, set())
    if payload.status not in allowed:
        raise HTTPException(status_code=400, detail="Invalid transition")

    # Check who can trigger EN_ROUTE and ARRIVED based on service_model
    is_customer = current_user.id == job.customer_id
    is_provider = current_user.id == job.provider_id
    is_at_location = job.service_model == "at_location"

    if payload.status == JobStatus.EN_ROUTE:
        # For at_location: customer marks en_route (they are traveling)
        # For home_visit: provider marks en_route (they are traveling)
        if is_at_location and not is_customer:
            raise HTTPException(status_code=403, detail="Only customer can mark en_route for at_location jobs")
        elif not is_at_location and not is_provider:
            raise HTTPException(status_code=403, detail="Only provider can mark en_route for home_visit jobs")

    if payload.status == JobStatus.ARRIVED:
        # For home_visit: provider confirms their own arrival
        # For at_location: either customer or provider can confirm customer's arrival
        if not is_at_location and not is_provider:
            raise HTTPException(status_code=403, detail="Only provider can confirm arrival for home_visit jobs")
        # For at_location, both customer and provider can mark arrived

    # Track timestamps for various status changes
    old_status = job.status
    if payload.status == JobStatus.EN_ROUTE:
        job.en_route_at = datetime.utcnow()
    elif payload.status == JobStatus.ARRIVED:
        job.arrived_at = datetime.utcnow()
    elif payload.status == JobStatus.PROVIDER_COMPLETED:
        job.provider_completed_at = datetime.utcnow()
        # Send notification to client
        notify_job_completed_for_client(db, job)

    job.status = payload.status
    db.commit()
    db.refresh(job)

    # Send notification for status changes (EN_ROUTE, ARRIVED, IN_PROGRESS)
    if payload.status in {JobStatus.EN_ROUTE, JobStatus.ARRIVED, JobStatus.IN_PROGRESS}:
        notify_job_status_change(db, job, old_status, payload.status, current_user)

    return job_to_schema(job, db)


@router.post("/{job_id}/review", response_model=SubmitReviewResponse)
def submit_review(
    job_id: str,
    payload: SubmitReviewRequest,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Customer submits a review for the provider after job completion."""
    job = None

    # Try public_id first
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

    # Customer reviews provider
    if job.customer_id != current_user.id:
        raise HTTPException(status_code=403, detail="Only the customer can review the provider")

    if job.status != JobStatus.COMPLETED:
        raise HTTPException(status_code=400, detail="Job must be completed first")

    # Check if already reviewed
    existing = db.query(Review).filter(
        Review.job_id == job.id,
        Review.reviewer_user_id == current_user.id
    ).first()
    if existing:
        raise HTTPException(status_code=400, detail="You already reviewed this provider")

    # Validate rating
    if payload.rating < 1 or payload.rating > 5:
        raise HTTPException(status_code=400, detail="Rating must be 1-5")

    # Create review (customer reviewing provider)
    review = Review(
        job_id=job.id,
        reviewer_user_id=current_user.id,
        reviewee_user_id=job.provider_id,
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


@router.post("/{job_id}/client-confirm", response_model=ClientConfirmResponse)
def client_confirm_job(
    job_id: str,
    payload: ClientConfirmRequest,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """
    Client confirms that the job was completed satisfactorily.
    This also submits a rating and triggers the payment flow.
    """
    job = None

    # Try public_id first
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

    # Only the customer can confirm
    if job.customer_id != current_user.id:
        raise HTTPException(status_code=403, detail="Only the customer can confirm job completion")

    # Job must be in provider_completed status
    if job.status != JobStatus.PROVIDER_COMPLETED:
        raise HTTPException(
            status_code=400,
            detail=f"Job must be in 'provider_completed' status to confirm. Current: {job.status.value}"
        )

    # Validate rating
    if payload.rating < 1 or payload.rating > 5:
        raise HTTPException(status_code=400, detail="Rating must be between 1 and 5")

    # Update job status and timestamp
    # Set to CLIENT_CONFIRMED - provider must confirm payment to move to COMPLETED
    job.status = JobStatus.CLIENT_CONFIRMED
    job.client_confirmed_at = datetime.utcnow()

    # Update price if client confirmed a different amount
    if payload.confirmed_amount:
        job.price_quote = payload.confirmed_amount
        # Recalculate platform fee
        payment_service = PaymentService(db)
        payment_service.set_job_payment_details(
            job=job,
            payment_method=job.payment_method,
            job_price=payload.confirmed_amount
        )

    # Create review (client rating the provider)
    existing_review = db.query(Review).filter(
        Review.job_id == job.id,
        Review.reviewer_user_id == current_user.id
    ).first()

    if not existing_review:
        review = Review(
            job_id=job.id,
            reviewer_user_id=current_user.id,
            reviewee_user_id=job.provider_id,
            rating=payload.rating,
            comment=payload.review
        )
        db.add(review)

    db.commit()
    db.refresh(job)

    # Notify provider that client has confirmed
    notify_client_confirmed(db, job)

    # Determine next steps based on payment method
    payment_required = job.payment_method == PaymentMethod.MOBILE_MONEY

    return ClientConfirmResponse(
        success=True,
        message="Kazi imethibitishwa. Asante!" if not payment_required else "Kazi imethibitishwa. Tafadhali kamilisha malipo.",
        job=job_to_schema(job, db),
        payment_required=payment_required,
        payment_amount=job.price_quote if payment_required else None,
        platform_fee=job.platform_fee if payment_required else None,
    )
