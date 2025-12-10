from pydantic import BaseModel
from typing import Optional
from datetime import datetime

from app.models.job import JobItemStatus


class ProviderJobItemResponse(BaseModel):
    """Job item in provider response."""
    id: int
    name: str
    price: int = 0
    status: str = "pending"
    completed_at: Optional[str] = None

    class Config:
        from_attributes = True


class ProviderStats(BaseModel):
    earnings_today: float
    earnings_month: float
    active_jobs: int
    completed_jobs: int
    rating: float
    total_reviews: int
    pending_requests: int


class BookingRequestResponse(BaseModel):
    job_id: int
    customer_id: int
    customer_name: str
    service: str
    description: Optional[str]
    subservices: Optional[list[str]] = None  # List of selected subservices
    scheduled_date: Optional[str]
    scheduled_time: Optional[str]
    location_lat: Optional[float]
    location_lng: Optional[float]
    price: float
    distance_km: float
    created_at: str


class AcceptRejectBookingRequest(BaseModel):
    reason: Optional[str] = None  # Optional rejection reason


class AcceptRejectBookingResponse(BaseModel):
    success: bool
    message: str
    job_id: int
    new_status: str


class ProviderJobResponse(BaseModel):
    """Response model for a provider's job (accepted, in_progress, completed)"""
    job_id: int
    public_id: Optional[str] = None  # URL-safe ID for deep links
    customer_id: int
    customer_name: str
    customer_phone: Optional[str] = None
    customer_photo: Optional[str] = None  # Full URL to customer avatar
    service: str
    description: Optional[str] = None
    scheduled_date: Optional[str] = None
    scheduled_time: Optional[str] = None
    location_lat: Optional[float] = None
    location_lng: Optional[float] = None
    price: float
    status: str
    created_at: str
    updated_at: Optional[str] = None
    platform_fee: int = 0
    platform_fee_status: str = "pending"
    has_reviewed: bool = False
    # En route tracking fields
    en_route_at: Optional[str] = None
    arrived_at: Optional[str] = None
    service_model: str = "home_visit"  # 'home_visit' or 'at_location'
    # Job items (subservices)
    items: list[ProviderJobItemResponse] = []


class UpdateJobStatusRequest(BaseModel):
    """Request model for updating job status"""
    status: str  # "in_progress" or "completed"


class UpdateJobStatusResponse(BaseModel):
    """Response model for job status update"""
    success: bool
    message: str
    job_id: int
    new_status: str


class ConfirmPaymentResponse(BaseModel):
    """Response for payment confirmation"""
    success: bool
    message: str
    job_id: int
    platform_fee_status: str


class SubmitReviewRequest(BaseModel):
    """Request to submit a review"""
    rating: int  # 1-5 stars
    comment: Optional[str] = None


class SubmitReviewResponse(BaseModel):
    """Response for review submission"""
    success: bool
    message: str
    review_id: int


class JobReviewInfo(BaseModel):
    """Review info embedded in job responses"""
    my_review: Optional[dict] = None  # Review given by current user
    their_review: Optional[dict] = None  # Review received from other party
    can_review: bool = False  # Whether current user can still submit review


# En route tracking schemas
class EnRouteRequest(BaseModel):
    """Request to mark job as en route"""
    lat: Optional[float] = None  # Traveler's starting location
    lng: Optional[float] = None


class EnRouteResponse(BaseModel):
    """Response for en route action"""
    success: bool
    message: str
    job_id: int
    new_status: str
    distance_km: Optional[float] = None  # Distance to destination


class ArrivedResponse(BaseModel):
    """Response for arrived action"""
    success: bool
    message: str
    job_id: int
    new_status: str


class UpdateJobItemStatusRequest(BaseModel):
    """Request to update a job item status"""
    status: str  # "pending", "in_progress", "completed"


class UpdateJobItemStatusResponse(BaseModel):
    """Response for job item status update"""
    success: bool
    message: str
    item_id: int
    new_status: str
