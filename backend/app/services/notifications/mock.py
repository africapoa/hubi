import logging

from app.services.notifications.base import NotificationPayload, NotificationProvider

logger = logging.getLogger(__name__)


class MockNotificationProvider(NotificationProvider):
    """Mock notification provider for development/testing."""

    def send_to_token(self, token: str, payload: NotificationPayload) -> bool:
        logger.info(f"[MOCK] Sending notification to token: {token[:20]}...")
        logger.info(f"[MOCK] Title: {payload.title}")
        logger.info(f"[MOCK] Body: {payload.body}")
        if payload.data:
            logger.info(f"[MOCK] Data: {payload.data}")
        return True

    def send_to_tokens(self, tokens: list[str], payload: NotificationPayload) -> dict:
        logger.info(f"[MOCK] Sending notification to {len(tokens)} tokens")
        logger.info(f"[MOCK] Title: {payload.title}")
        logger.info(f"[MOCK] Body: {payload.body}")
        return {"success_count": len(tokens), "failure_count": 0}
