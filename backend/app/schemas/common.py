from datetime import datetime
from typing import Any

from pydantic import BaseModel


class ORMBase(BaseModel):
    class Config:
        from_attributes = True


class MessageResponse(BaseModel):
    message: str


class HealthzResponse(BaseModel):
    status: str
    timestamp: datetime


class Paginated(BaseModel):
    total: int
    results: list[Any]
