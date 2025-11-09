from abc import ABC, abstractmethod


class SMSProvider(ABC):
    @abstractmethod
    def send(self, phone: str, message: str) -> None:
        raise NotImplementedError
