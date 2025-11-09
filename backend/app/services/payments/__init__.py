from app.services.payments.base import PaymentProvider
from app.services.payments.mock import MockPaymentProvider


def get_payment_provider() -> PaymentProvider:
    return MockPaymentProvider()
