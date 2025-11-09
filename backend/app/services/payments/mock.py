import uuid

from app.services.payments.base import PaymentProvider, PaymentResult


class MockPaymentProvider(PaymentProvider):
    def charge(self, phone: str, amount: int, currency: str) -> PaymentResult:
        return PaymentResult(external_ref=str(uuid.uuid4()), status="paid")
