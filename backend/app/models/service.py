from datetime import datetime, time
from sqlalchemy import Boolean, Column, DateTime, ForeignKey, Integer, String, Text, Time
from sqlalchemy.orm import relationship

from app.db import Base


class ServiceOffering(Base):
    __tablename__ = "service_offerings"

    id = Column(Integer, primary_key=True)
    provider_profile_id = Column(Integer, ForeignKey("provider_profiles.id", ondelete="CASCADE"), nullable=False)
    category_id = Column(Integer, ForeignKey("service_categories.id"))
    name = Column(String(255), nullable=False)
    description = Column(Text)
    price_tsh = Column(Integer)
    duration_minutes = Column(Integer)
    available_from = Column(Time)
    available_to = Column(Time)
    display_order = Column(Integer, default=0)
    is_active = Column(Boolean, default=True)
    created_at = Column(DateTime, default=datetime.utcnow)
    updated_at = Column(DateTime, onupdate=datetime.utcnow)

    # Relationships
    provider = relationship("ProviderProfile", back_populates="service_offerings")
    images = relationship("ServiceOfferingImage", back_populates="service_offering",
                         cascade="all, delete-orphan", order_by="ServiceOfferingImage.display_order")


class ServiceOfferingImage(Base):
    __tablename__ = "service_offering_images"

    id = Column(Integer, primary_key=True)
    service_offering_id = Column(Integer, ForeignKey("service_offerings.id", ondelete="CASCADE"), nullable=False)
    image_url = Column(String(512), nullable=False)
    caption = Column(Text)
    display_order = Column(Integer, default=0)
    file_size_bytes = Column(Integer)
    width_px = Column(Integer)
    height_px = Column(Integer)
    uploaded_at = Column(DateTime, default=datetime.utcnow)
    is_primary = Column(Boolean, default=False)

    # Relationships
    service_offering = relationship("ServiceOffering", back_populates="images")
