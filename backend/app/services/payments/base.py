from abc import ABC, abstractmethod
from dataclasses import dataclass


@dataclass
class PaymentResult:
    external_ref: str
    status: str


class PaymentProvider(ABC):
    @abstractmethod
    def charge(self, phone: str, amount: int, currency: str) -> PaymentResult:
        raise NotImplementedError
