from datetime import datetime
from enum import Enum
import secrets

from sqlalchemy import Column, DateTime, Enum as SQLEnum, ForeignKey, Integer, Numeric, String, Text
from sqlalchemy.dialects.postgresql import JSONB
from sqlalchemy.orm import relationship

from app.db import Base
from app.models._helpers import enum_values


def generate_job_public_id(length: int = 10) -> str:
    """Generate a URL-safe random ID for jobs (alphanumeric, no ambiguous chars)."""
    alphabet = "23456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz"
    return "".join(secrets.choice(alphabet) for _ in range(length))


class JobStatus(str, Enum):
    REQUESTED = "requested"
    ACCEPTED = "accepted"
    IN_PROGRESS = "in_progress"
    COMPLETED = "completed"
    CANCELLED = "cancelled"


class PaymentStatus(str, Enum):
    INITIATED = "initiated"
    PENDING = "pending"
    PAID = "paid"
    FAILED = "failed"
    REFUNDED = "refunded"


class PaymentChannel(str, Enum):
    MPESA = "mpesa"
    TIGOPESA = "tigopesa"
    AIRTEL = "airtel"
    MOCK = "mock"


class Job(Base):
    __tablename__ = "jobs"

    id = Column(Integer, primary_key=True)
    public_id = Column(String(12), unique=True, index=True, default=generate_job_public_id)
    customer_id = Column(Integer, ForeignKey("users.id"), nullable=False)
    provider_id = Column(Integer, ForeignKey("users.id"), nullable=False)
    category_id = Column(Integer, ForeignKey("service_categories.id"), nullable=False)
    title = Column(String(255), nullable=False)
    description = Column(Text)
    photos = Column(JSONB, default=list)
    location_lat = Column(String(64))
    location_lng = Column(String(64))
    scheduled_at = Column(DateTime)
    status = Column(
        SQLEnum(JobStatus, name="jobstatus", values_callable=enum_values),
        default=JobStatus.REQUESTED,
    )
    price_quote = Column(Integer)
    currency = Column(String(8), default="TZS")
    commission_rate = Column(Numeric(precision=5, scale=4), default=0.075)

    # Service location fields
    service_location_type = Column(String(20), default="customer_location")  # 'customer_location' or 'provider_location'
    appointment_time = Column(DateTime)
    provider_address = Column(Text)

    created_at = Column(DateTime, default=datetime.utcnow)
    updated_at = Column(DateTime, default=datetime.utcnow, onupdate=datetime.utcnow)

    category = relationship("ServiceCategory")
    customer = relationship("User", foreign_keys=[customer_id])
    provider = relationship("User", foreign_keys=[provider_id])


class Payment(Base):
    __tablename__ = "payments"

    id = Column(Integer, primary_key=True)
    job_id = Column(Integer, ForeignKey("jobs.id"), nullable=False)
    amount_gross = Column(Integer, nullable=False)
    commission_amount = Column(Integer, nullable=False)
    provider_payout = Column(Integer, nullable=False)
    currency = Column(String(8), default="TZS")
    status = Column(
        SQLEnum(PaymentStatus, name="paymentstatus", values_callable=enum_values),
        default=PaymentStatus.INITIATED,
    )
    channel = Column(
        SQLEnum(PaymentChannel, name="paymentchannel", values_callable=enum_values),
        default=PaymentChannel.MOCK,
    )
    external_ref = Column(String(255))
    created_at = Column(DateTime, default=datetime.utcnow)

    job = relationship("Job")


class ChatMessage(Base):
    __tablename__ = "chat_messages"

    id = Column(Integer, primary_key=True)
    job_id = Column(Integer, ForeignKey("jobs.id"), nullable=False)
    sender_user_id = Column(Integer, ForeignKey("users.id"), nullable=False)
    body = Column(Text, nullable=False)
    media_url = Column(String(512))
    created_at = Column(DateTime, default=datetime.utcnow)


class Review(Base):
    __tablename__ = "reviews"

    id = Column(Integer, primary_key=True)
    job_id = Column(Integer, ForeignKey("jobs.id"), nullable=False)
    reviewer_user_id = Column(Integer, ForeignKey("users.id"), nullable=False)
    reviewee_user_id = Column(Integer, ForeignKey("users.id"), nullable=False)
    rating = Column(Integer, nullable=False)
    comment = Column(Text)
    created_at = Column(DateTime, default=datetime.utcnow)
