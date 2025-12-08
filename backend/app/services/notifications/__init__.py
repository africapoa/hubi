from app.config import get_settings
from app.services.notifications.base import NotificationProvider
from app.services.notifications.mock import MockNotificationProvider


def get_notification_provider(provider_name: str | None = None) -> NotificationProvider:
    """Get notification provider based on configuration."""
    settings = get_settings()
    provider = provider_name or getattr(settings, 'notification_provider', 'mock')
    print(f"[NOTIFICATIONS] Getting provider: {provider}")

    if provider == "fcm":
        from app.services.notifications.fcm import FCMNotificationProvider
        print("[NOTIFICATIONS] Creating FCM provider")
        return FCMNotificationProvider()

    # Default to mock provider
    print("[NOTIFICATIONS] Creating Mock provider")
    return MockNotificationProvider()
