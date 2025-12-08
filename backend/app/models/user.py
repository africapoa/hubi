from datetime import datetime
from enum import Enum
import secrets
import string

from sqlalchemy import Boolean, Column, DateTime, Enum as SQLEnum, Float, ForeignKey, Integer, String, Text
from sqlalchemy.dialects.postgresql import ARRAY
from sqlalchemy.orm import relationship

from app.db import Base
from app.models._helpers import enum_values


def generate_public_id(length: int = 8) -> str:
    """Generate a URL-safe random ID (alphanumeric, no ambiguous chars)."""
    # Use only unambiguous characters (no 0/O, 1/l/I)
    alphabet = "23456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz"
    return "".join(secrets.choice(alphabet) for _ in range(length))


class UserRole(str, Enum):
    CUSTOMER = "customer"
    PROVIDER = "provider"
    ADMIN = "admin"


class KYCStatus(str, Enum):
    PENDING = "pending"
    APPROVED = "approved"
    REJECTED = "rejected"


class AuthProvider(str, Enum):
    PASSWORD = "password"
    GOOGLE = "google"
    OTP = "otp"


class User(Base):
    __tablename__ = "users"

    id = Column(Integer, primary_key=True, index=True)
    public_id = Column(String(12), unique=True, index=True, default=generate_public_id)
    role = Column(
        SQLEnum(UserRole, name="userrole", values_callable=enum_values),
        nullable=False,
        default=UserRole.CUSTOMER,
    )
    name = Column(String(255), nullable=False)
    phone = Column(String(32), unique=True, index=True)
    email = Column(String(255), unique=True, index=True, nullable=False)
    hashed_password = Column(String(255), nullable=False)
    avatar_url = Column(String(512))
    cover_photo_url = Column(String(512))
    fcm_token = Column(String(512))  # Firebase Cloud Messaging token for push notifications
    last_active_at = Column(DateTime)  # Updated on every authenticated API call
    languages = Column(ARRAY(String(10)), default=list)
    is_verified = Column(Boolean, default=False)
    kyc_status = Column(
        SQLEnum(KYCStatus, name="kycstatus", values_callable=enum_values),
        default=KYCStatus.PENDING,
    )
    auth_provider = Column(
        SQLEnum(AuthProvider, name="authprovider", values_callable=enum_values),
        nullable=False,
        default=AuthProvider.PASSWORD,
    )
    provider_subject = Column(String(255), index=True)
    created_at = Column(DateTime, default=datetime.utcnow)

    provider_profile = relationship("ProviderProfile", back_populates="user", uselist=False)
    addresses = relationship("Address", back_populates="user")
    push_notifications = relationship("PushNotification", back_populates="user")


class ProviderProfile(Base):
    __tablename__ = "provider_profiles"

    id = Column(Integer, primary_key=True)
    user_id = Column(Integer, ForeignKey("users.id"), nullable=False, unique=True)
    categories = Column(ARRAY(String(64)), default=list)
    hourly_rate = Column(Integer)
    service_area_geojson = Column(Text)
    bio = Column(Text)
    years_experience = Column(Integer, default=0)
    avg_rating = Column(Integer, default=0)
    jobs_completed = Column(Integer, default=0)
    is_featured = Column(Boolean, default=False)

    # Service location fields
    business_address = Column(Text)
    business_location_lat = Column(Float)
    business_location_lng = Column(Float)
    accepts_home_visits = Column(Boolean, default=True)
    accepts_at_location = Column(Boolean, default=False)

    # Profile customization
    cover_photo_url = Column(String(512))

    user = relationship("User", back_populates="provider_profile")
    service_offerings = relationship("ServiceOffering", back_populates="provider", cascade="all, delete-orphan")


class Address(Base):
    __tablename__ = "addresses"

    id = Column(Integer, primary_key=True)
    user_id = Column(Integer, ForeignKey("users.id"), nullable=False)
    label = Column(String(255))
    line1 = Column(String(255))
    ward = Column(String(255))
    district = Column(String(255))
    region = Column(String(255))
    lat = Column(String(64))
    lng = Column(String(64))

    user = relationship("User", back_populates="addresses")
