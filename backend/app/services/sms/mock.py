from loguru import logger

from app.services.sms.base import SMSProvider


class MockSMSProvider(SMSProvider):
    def send(self, phone: str, message: str) -> None:
        logger.info(f"Mock SMS to {phone}: {message}")
