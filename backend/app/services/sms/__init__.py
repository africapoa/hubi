from app.config import get_settings
from app.services.sms.base import SMSProvider
from app.services.sms.mock import MockSMSProvider


def get_sms_provider(provider_name: str | None = None) -> SMSProvider:
    """Get SMS provider based on configuration."""
    settings = get_settings()
    provider = provider_name or settings.otp_sms_provider

    if provider == "beem":
        from app.services.sms.beem import BeemSMSProvider
        return BeemSMSProvider()

    # Default to mock provider
    return MockSMSProvider()
