from datetime import datetime
from typing import Optional

from pydantic import BaseModel, Field

from app.models.job import JobStatus, PaymentChannel, PaymentStatus, PaymentMethod, JobItemStatus


class SelectedServiceItem(BaseModel):
    """Selected service item with name and price."""
    name: str
    price: int = 0


class JobCreate(BaseModel):
    """Create a job/booking request.

    provider_id: Public ID of the provider (8-char string)
    """
    provider_id: str  # public_id
    category: str  # Category name
    title: Optional[str] = None  # Auto-generated if not provided
    description: Optional[str] = None
    photos: list[str] = Field(default_factory=list)
    location_lat: Optional[str] = None
    location_lng: Optional[str] = None
    scheduled_at: Optional[datetime] = None
    price_expectation: Optional[str] = None
    contact_name: Optional[str] = None
    contact_phone: Optional[str] = None
    # Support both old format (list of strings) and new format (list of objects with price)
    selected_services: Optional[list[str | SelectedServiceItem]] = None
    payment_method: str = "cash"  # "cash" or "mobile_money"
    service_model: str = "home_visit"  # "home_visit" or "at_location"


class JobUpdateStatus(BaseModel):
    status: JobStatus


class JobProviderInfo(BaseModel):
    """Provider info embedded in job responses."""
    id: str  # public_id
    name: str
    phone: Optional[str] = None
    photo_url: Optional[str] = None
    category: str


class JobItemSchema(BaseModel):
    """Job item in response."""
    id: int
    name: str
    price: int = 0
    status: JobItemStatus = JobItemStatus.PENDING
    completed_at: Optional[datetime] = None

    class Config:
        from_attributes = True


class Job(BaseModel):
    id: int
    public_id: str  # URL-safe public ID for deep links
    job_id: str  # For display (formatted ID)
    customer_id: int
    provider_id: int
    title: str
    description: Optional[str]
    photos: list[str]
    location_lat: Optional[str]
    location_lng: Optional[str]
    scheduled_at: Optional[datetime]
    status: JobStatus
    price_expectation: Optional[str] = None
    currency: str
    created_at: datetime
    updated_at: datetime
    # Embedded provider info for list views
    provider: Optional[JobProviderInfo] = None
    # Payment fields
    payment_method: str = "cash"
    platform_fee: int = 0
    platform_fee_status: str = "pending"
    provider_payment_status: str = "pending"
    # Client confirmation fields
    client_confirmed_at: Optional[datetime] = None
    provider_completed_at: Optional[datetime] = None
    # Job items (subservices)
    items: list[JobItemSchema] = Field(default_factory=list)
    # Service model: "home_visit" or "at_location"
    service_model: str = "home_visit"

    class Config:
        from_attributes = True


class PaymentCreate(BaseModel):
    job_id: int
    amount_gross: int
    channel: PaymentChannel = PaymentChannel.MOCK


class Payment(BaseModel):
    id: int
    job_id: int
    amount_gross: int
    commission_amount: int
    provider_payout: int
    currency: str
    status: PaymentStatus
    channel: PaymentChannel
    external_ref: str | None
    created_at: datetime

    class Config:
        from_attributes = True


class ChatMessageCreate(BaseModel):
    job_id: int
    body: str
    media_url: Optional[str] = None


class ChatMessage(BaseModel):
    id: int
    job_id: int
    sender_user_id: int
    body: str
    media_url: Optional[str]
    created_at: datetime

    class Config:
        from_attributes = True


class ReviewCreate(BaseModel):
    job_id: int
    reviewee_user_id: int
    rating: int = Field(ge=1, le=5)
    comment: Optional[str] = None


class Review(BaseModel):
    id: int
    job_id: int
    reviewer_user_id: int
    reviewee_user_id: int
    rating: int
    comment: Optional[str]
    created_at: datetime

    class Config:
        from_attributes = True


class ClientConfirmRequest(BaseModel):
    """Request body for client confirming job completion."""
    rating: int = Field(ge=1, le=5, description="Rating 1-5 stars")
    review: Optional[str] = Field(None, description="Optional review text")
    confirmed_amount: Optional[int] = Field(None, description="Confirmed payment amount in TZS (if different from quote)")


class ClientConfirmResponse(BaseModel):
    """Response after client confirms job completion."""
    success: bool
    message: str
    job: "Job"
    payment_required: bool = False
    payment_amount: Optional[int] = None
    platform_fee: Optional[int] = None
