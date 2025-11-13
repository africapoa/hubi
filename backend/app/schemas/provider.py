from pydantic import BaseModel
from typing import Optional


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
