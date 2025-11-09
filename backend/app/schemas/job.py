from datetime import datetime
from typing import Optional

from pydantic import BaseModel, Field

from app.models.job import JobStatus, PaymentChannel, PaymentStatus


class JobCreate(BaseModel):
    provider_id: int
    category_id: int
    title: str
    description: Optional[str] = None
    photos: list[str] = Field(default_factory=list)
    location_lat: Optional[str] = None
    location_lng: Optional[str] = None
    scheduled_at: Optional[datetime] = None
    price_quote: Optional[int] = None


class JobUpdateStatus(BaseModel):
    status: JobStatus


class Job(BaseModel):
    id: int
    customer_id: int
    provider_id: int
    category_id: int
    title: str
    description: Optional[str]
    photos: list[str]
    location_lat: Optional[str]
    location_lng: Optional[str]
    scheduled_at: Optional[datetime]
    status: JobStatus
    price_quote: Optional[int]
    currency: str
    commission_rate: float
    created_at: datetime
    updated_at: datetime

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
