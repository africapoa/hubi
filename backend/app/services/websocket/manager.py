"""
WebSocket connection manager with Redis pub/sub for scaling.
"""
import asyncio
import json
import logging
from typing import Optional

from fastapi import WebSocket
import redis.asyncio as aioredis
import redis as sync_redis

from app.config import get_settings
from .events import WebSocketEvent, EventType

logger = logging.getLogger(__name__)
settings = get_settings()

# Redis channel for WebSocket messages
REDIS_CHANNEL = "hubi:websocket:broadcast"

# Sync Redis client for publishing from sync contexts
_sync_redis: Optional[sync_redis.Redis] = None


def get_sync_redis() -> sync_redis.Redis:
    """Get sync Redis client for publishing from sync contexts."""
    global _sync_redis
    if _sync_redis is None:
        _sync_redis = sync_redis.from_url(
            settings.redis_url,
            encoding="utf-8",
            decode_responses=True
        )
    return _sync_redis


def publish_event_sync(user_ids: list[int], event: WebSocketEvent):
    """
    Publish event to Redis using sync client.
    Safe to call from sync contexts (like FastAPI sync endpoints).
    """
    try:
        redis = get_sync_redis()
        payload = json.dumps({
            "user_ids": user_ids,
            "event": event.model_dump()
        })
        redis.publish(REDIS_CHANNEL, payload)
        print(f"[WebSocket] Published event {event.type} to users {user_ids}")
    except Exception as e:
        print(f"[WebSocket] Failed to publish event: {e}")


class ConnectionManager:
    """
    Manages WebSocket connections per user.
    Uses Redis pub/sub to broadcast messages across backend instances.
    """

    def __init__(self):
        self._connections: dict[int, list[WebSocket]] = {}  # user_id -> [websockets]
        self._redis: Optional[aioredis.Redis] = None
        self._pubsub_task: Optional[asyncio.Task] = None

    async def _get_redis(self) -> aioredis.Redis:
        """Get or create Redis connection."""
        if self._redis is None:
            self._redis = aioredis.from_url(
                settings.redis_url,
                encoding="utf-8",
                decode_responses=True
            )
        return self._redis

    async def start_pubsub_listener(self):
        """Start listening for Redis pub/sub messages."""
        if self._pubsub_task is not None:
            return

        async def listener():
            redis = await self._get_redis()
            pubsub = redis.pubsub()
            await pubsub.subscribe(REDIS_CHANNEL)
            print("[WebSocket] Started Redis pub/sub listener")

            try:
                async for message in pubsub.listen():
                    if message["type"] == "message":
                        print(f"[WebSocket] Received pub/sub message: {message['data'][:100]}...")
                        await self._handle_pubsub_message(message["data"])
            except asyncio.CancelledError:
                await pubsub.unsubscribe(REDIS_CHANNEL)
                print("[WebSocket] Stopped Redis pub/sub listener")

        self._pubsub_task = asyncio.create_task(listener())

    async def stop_pubsub_listener(self):
        """Stop the pub/sub listener."""
        if self._pubsub_task:
            self._pubsub_task.cancel()
            try:
                await self._pubsub_task
            except asyncio.CancelledError:
                pass
            self._pubsub_task = None

    async def _handle_pubsub_message(self, data: str):
        """Handle incoming pub/sub message and route to connected users."""
        try:
            payload = json.loads(data)
            user_ids = payload.get("user_ids", [])
            event_data = payload.get("event")

            print(f"[WebSocket] Routing message to users: {user_ids}, connected: {list(self._connections.keys())}")
            for user_id in user_ids:
                await self._send_to_user_local(user_id, event_data)
        except Exception as e:
            print(f"[WebSocket] Error handling pub/sub message: {e}")

    async def connect(self, websocket: WebSocket, user_id: int):
        """Accept a new WebSocket connection for a user."""
        await websocket.accept()

        if user_id not in self._connections:
            self._connections[user_id] = []
        self._connections[user_id].append(websocket)

        print(f"[WebSocket] User {user_id} connected. Total connections: {len(self._connections[user_id])}")

        # Send connected confirmation
        await websocket.send_json({
            "type": EventType.CONNECTED.value,
            "data": {"user_id": user_id}
        })

    def disconnect(self, websocket: WebSocket, user_id: int):
        """Remove a WebSocket connection."""
        if user_id in self._connections:
            if websocket in self._connections[user_id]:
                self._connections[user_id].remove(websocket)
            if not self._connections[user_id]:
                del self._connections[user_id]
        print(f"[WebSocket] User {user_id} disconnected")

    async def _send_to_user_local(self, user_id: int, event: dict):
        """Send event to user's connections on this instance."""
        if user_id not in self._connections:
            print(f"[WebSocket] User {user_id} NOT connected - skipping send")
            return

        dead_connections = []
        for websocket in self._connections[user_id]:
            try:
                await websocket.send_json(event)
                print(f"[WebSocket] Sent event to user {user_id}: {event.get('type', 'unknown')}")
            except Exception as e:
                print(f"[WebSocket] Failed to send to user {user_id}: {e}")
                dead_connections.append(websocket)

        # Clean up dead connections
        for ws in dead_connections:
            self._connections[user_id].remove(ws)

    async def send_to_user(self, user_id: int, event: WebSocketEvent):
        """
        Send event to a specific user.
        Publishes to Redis so all instances can deliver.
        """
        await self._publish_event([user_id], event)

    async def send_to_users(self, user_ids: list[int], event: WebSocketEvent):
        """
        Send event to multiple users.
        Publishes to Redis so all instances can deliver.
        """
        await self._publish_event(user_ids, event)

    async def _publish_event(self, user_ids: list[int], event: WebSocketEvent):
        """Publish event to Redis for all instances to handle."""
        redis = await self._get_redis()
        payload = json.dumps({
            "user_ids": user_ids,
            "event": event.model_dump()
        })
        await redis.publish(REDIS_CHANNEL, payload)
        logger.debug(f"[WebSocket] Published event {event.type} to users {user_ids}")


# Singleton instance
_manager: Optional[ConnectionManager] = None


def get_connection_manager() -> ConnectionManager:
    """Get the singleton ConnectionManager instance."""
    global _manager
    if _manager is None:
        _manager = ConnectionManager()
    return _manager
