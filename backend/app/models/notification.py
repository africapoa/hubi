from datetime import datetime

from sqlalchemy import Boolean, Column, DateTime, ForeignKey, Integer, JSON, String, Text
from sqlalchemy.orm import relationship

from app.db import Base


class PushNotification(Base):
    __tablename__ = "push_notifications"

    id = Column(Integer, primary_key=True)
    user_id = Column(Integer, ForeignKey("users.id", ondelete="CASCADE"), nullable=False)
    title = Column(String(255), nullable=False)
    body = Column(Text, nullable=False)
    notification_type = Column(String(50), nullable=False)  # job_status, booking, promo
    reference_id = Column(Integer, nullable=True)  # job_id, booking_id, etc.
    data = Column(JSON, nullable=True)
    is_critical = Column(Boolean, nullable=False, default=False)
    fcm_message_id = Column(String(255), nullable=True)
    fcm_sent_at = Column(DateTime, nullable=True)
    delivered_at = Column(DateTime, nullable=True)
    sms_fallback_sent = Column(Boolean, nullable=False, default=False)
    sms_sent_at = Column(DateTime, nullable=True)
    created_at = Column(DateTime, nullable=False, default=datetime.utcnow)

    user = relationship("User", back_populates="push_notifications")

    @property
    def is_delivered(self) -> bool:
        return self.delivered_at is not None

    @property
    def needs_sms_fallback(self) -> bool:
        """Check if this notification needs SMS fallback."""
        if not self.is_critical:
            return False
        if self.delivered_at is not None:
            return False
        if self.sms_fallback_sent:
            return False
        if self.fcm_sent_at is None:
            return False
        # Check if more than 5 minutes since FCM was sent
        age = (datetime.utcnow() - self.fcm_sent_at).total_seconds()
        return age > 300  # 5 minutes
