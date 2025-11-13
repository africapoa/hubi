from sqlalchemy import Column, Integer, String

from app.db import Base


class ServiceCategory(Base):
    __tablename__ = "service_categories"

    id = Column(Integer, primary_key=True)
    slug = Column(String(64), unique=True, nullable=False)
    name_en = Column(String(255), nullable=False)
    name_sw = Column(String(255), nullable=False)
    icon = Column(String(255))
    service_type = Column(String(20), default="mobile")  # 'mobile', 'fixed', or 'both'
