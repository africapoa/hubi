"""
WebSocket endpoint for real-time communication.
"""
import logging
from fastapi import APIRouter, WebSocket, WebSocketDisconnect, Query
from jose import jwt, JWTError

from app.config import get_settings
from app.services.websocket import get_connection_manager

logger = logging.getLogger(__name__)
router = APIRouter(tags=["websocket"])
settings = get_settings()


def verify_token(token: str) -> int | None:
    """Verify JWT token and return user_id."""
    try:
        payload = jwt.decode(token, settings.jwt_secret, algorithms=["HS256"])
        user_id = int(payload.get("sub"))
        return user_id
    except (JWTError, ValueError, TypeError) as e:
        logger.warning(f"[WebSocket] Token verification failed: {e}")
        return None


@router.websocket("/ws")
async def websocket_endpoint(
    websocket: WebSocket,
    token: str = Query(..., description="JWT access token")
):
    """
    WebSocket endpoint for real-time updates.

    Connect with: ws://host/v1/ws?token=<jwt_token>

    Events received:
    - job_created: New booking request (for providers)
    - job_status_changed: Job status update (for customers/providers)
    - new_message: Chat message (future)
    """
    # Verify token
    user_id = verify_token(token)
    if user_id is None:
        await websocket.close(code=4001, reason="Invalid token")
        return

    manager = get_connection_manager()
    await manager.connect(websocket, user_id)

    try:
        while True:
            # Keep connection alive, handle incoming messages if needed
            data = await websocket.receive_text()
            # For now, we only broadcast server -> client
            # Client messages could be used for typing indicators, etc.
            logger.debug(f"[WebSocket] Received from user {user_id}: {data}")
    except WebSocketDisconnect:
        manager.disconnect(websocket, user_id)
    except Exception as e:
        logger.error(f"[WebSocket] Error for user {user_id}: {e}")
        manager.disconnect(websocket, user_id)
