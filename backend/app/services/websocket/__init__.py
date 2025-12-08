"""
WebSocket service for real-time communication.
Uses Redis pub/sub for message broadcasting across instances.
"""
from .manager import ConnectionManager, get_connection_manager, publish_event_sync
from .events import WebSocketEvent, EventType

__all__ = ["ConnectionManager", "get_connection_manager", "publish_event_sync", "WebSocketEvent", "EventType"]
