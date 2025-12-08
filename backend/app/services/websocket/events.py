"""
WebSocket event types and payload structures.
"""
from enum import Enum
from typing import Any, Optional
from pydantic import BaseModel


class EventType(str, Enum):
    """Types of real-time events."""
    # Job-related events
    JOB_CREATED = "job_created"
    JOB_STATUS_CHANGED = "job_status_changed"

    # Chat events (future)
    NEW_MESSAGE = "new_message"
    TYPING = "typing"

    # Connection events
    CONNECTED = "connected"
    ERROR = "error"


class WebSocketEvent(BaseModel):
    """Standard WebSocket event payload."""
    type: EventType
    data: dict[str, Any]
    job_id: Optional[str] = None

    def to_json(self) -> str:
        return self.model_dump_json()
