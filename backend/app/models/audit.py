from datetime import datetime

from sqlalchemy import Column, DateTime, ForeignKey, Integer, String, Text
from sqlalchemy.dialects.postgresql import JSONB

from app.db import Base


class AdminAudit(Base):
    __tablename__ = "admin_audits"

    id = Column(Integer, primary_key=True)
    actor_user_id = Column(Integer, ForeignKey("users.id"), nullable=False)
    action = Column(String(255), nullable=False)
    entity = Column(String(255), nullable=False)
    entity_id = Column(String(255), nullable=False)
    meta = Column(JSONB, default=dict)
    created_at = Column(DateTime, default=datetime.utcnow)
