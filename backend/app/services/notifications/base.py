from abc import ABC, abstractmethod
from dataclasses import dataclass
from typing import Optional


@dataclass
class NotificationPayload:
    """Payload for a push notification."""
    title: str
    body: str
    data: Optional[dict] = None  # Custom data for the app to handle


class NotificationProvider(ABC):
    """Abstract base class for notification providers."""

    @abstractmethod
    def send_to_token(self, token: str, payload: NotificationPayload) -> bool:
        """
        Send a notification to a specific device token.
        Returns True if successful, False otherwise.
        """
        pass

    @abstractmethod
    def send_to_tokens(self, tokens: list[str], payload: NotificationPayload) -> dict:
        """
        Send a notification to multiple device tokens.
        Returns dict with success_count and failure_count.
        """
        pass
