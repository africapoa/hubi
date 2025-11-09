from app.services.sms.base import SMSProvider
from app.services.sms.mock import MockSMSProvider


def get_sms_provider(provider_name: str | None = None) -> SMSProvider:
    # Extend with real providers as they are introduced.
    return MockSMSProvider()
