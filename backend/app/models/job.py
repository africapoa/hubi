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
    EN_ROUTE = "en_route"  # Traveler (provider or customer) has started journey
    ARRIVED = "arrived"  # Traveler has arrived at service location
    IN_PROGRESS = "in_progress"
    PROVIDER_COMPLETED = "provider_completed"  # Provider marked complete, awaiting client confirmation
    CLIENT_CONFIRMED = "client_confirmed"  # Client confirmed work done, awaiting provider payment confirmation
    COMPLETED = "completed"  # Provider confirmed payment received (or auto-confirmed after 48h)
    CANCELLED = "cancelled"
    DISPUTED = "disputed"  # Client reported an issue


class ServiceModel(str, Enum):
    HOME_VISIT = "home_visit"  # Provider travels to customer
    AT_LOCATION = "at_location"  # Customer travels to provider


class PaymentStatus(str, Enum):
    PENDING = "pending"      # Awaiting payment
    PAID = "paid"            # Payment received
    HELD = "held"            # In escrow (for mobile money)
    RELEASED = "released"    # Disbursed to provider
    FAILED = "failed"        # Payment failed
    REFUNDED = "refunded"    # Refunded to customer


class PaymentMethod(str, Enum):
    CASH = "cash"            # Customer pays provider directly
    MOBILE_MONEY = "mobile_money"  # Escrow via Selcom


class PaymentChannel(str, Enum):
    MPESA = "mpesa"
    TIGOPESA = "tigopesa"
    AIRTEL = "airtel"
    CASH = "cash"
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

    # Payment tracking
    payment_method = Column(
        SQLEnum(PaymentMethod, name="paymentmethod", values_callable=enum_values),
        default=PaymentMethod.CASH,
    )
    platform_fee = Column(Integer, default=0)  # Fee in TZS
    platform_fee_status = Column(
        SQLEnum(PaymentStatus, name="platformfeestatus", values_callable=enum_values),
        default=PaymentStatus.PENDING,
    )
    provider_payment_status = Column(
        SQLEnum(PaymentStatus, name="providerpaymentstatus", values_callable=enum_values),
        default=PaymentStatus.PENDING,
    )
    selcom_reference = Column(String(255))  # External payment reference

    # Service location fields
    service_location_type = Column(String(20), default="customer_location")  # 'customer_location' or 'provider_location'
    appointment_time = Column(DateTime)
    provider_address = Column(Text)

    # Client confirmation tracking
    client_confirmed_at = Column(DateTime)  # When client confirmed job completion
    provider_completed_at = Column(DateTime)  # When provider marked as complete

    # En route and arrival tracking
    en_route_at = Column(DateTime)  # When traveler started journey
    arrived_at = Column(DateTime)  # When traveler arrived at service location
    service_model = Column(String(20), default="home_visit")  # 'home_visit' or 'at_location'
    traveler_lat = Column(String(64))  # Current/starting location of traveler
    traveler_lng = Column(String(64))

    created_at = Column(DateTime, default=datetime.utcnow)
    updated_at = Column(DateTime, default=datetime.utcnow, onupdate=datetime.utcnow)

    category = relationship("ServiceCategory")
    customer = relationship("User", foreign_keys=[customer_id])
    provider = relationship("User", foreign_keys=[provider_id])
    items = relationship("JobItem", back_populates="job", cascade="all, delete-orphan")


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
        default=PaymentStatus.PENDING,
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


class JobItemStatus(str, Enum):
    PENDING = "pending"
    IN_PROGRESS = "in_progress"
    COMPLETED = "completed"


class JobItem(Base):
    """
    Individual service items within a job.
    Tracks each subservice that was selected during booking.
    """
    __tablename__ = "job_items"

    id = Column(Integer, primary_key=True)
    job_id = Column(Integer, ForeignKey("jobs.id"), nullable=False)
    name = Column(String(255), nullable=False)  # Service name
    price = Column(Integer, default=0)  # Price in TZS
    status = Column(
        SQLEnum(JobItemStatus, name="jobitemstatus", values_callable=enum_values),
        default=JobItemStatus.PENDING,
    )
    completed_at = Column(DateTime)  # When this item was marked complete
    created_at = Column(DateTime, default=datetime.utcnow)

    job = relationship("Job", back_populates="items")
