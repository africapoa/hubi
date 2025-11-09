from datetime import datetime, timedelta

from sqlalchemy import Column, DateTime, Integer, String

from app.db import Base


class OTP(Base):
    __tablename__ = "otps"

    id = Column(Integer, primary_key=True)
    phone = Column(String(32), nullable=False, index=True)
    code_hash = Column(String(255), nullable=False)
    expires_at = Column(DateTime, nullable=False, default=lambda: datetime.utcnow() + timedelta(minutes=5))
    attempts = Column(Integer, default=0)
