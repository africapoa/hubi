import json
from pathlib import Path

import requests
from loguru import logger

from app.services.sms.base import SMSProvider

# Secret file location - in backend folder, mounted as /app
SECRET_FILE = Path("/app/.secret")


def _load_beem_config() -> dict:
    """Load Beem credentials from .secret file."""
    if not SECRET_FILE.exists():
        raise RuntimeError(f"Secret file not found: {SECRET_FILE}")

    with open(SECRET_FILE) as f:
        data = json.load(f)

    beem = data.get("beem", {})
    if not beem.get("username") or not beem.get("password"):
        raise RuntimeError("Missing beem username/password in .secret")

    return beem


class BeemSMSProvider(SMSProvider):
    """Beem Africa SMS provider for Tanzania."""

    def __init__(self):
        config = _load_beem_config()
        self.url = config.get("url", "https://apisms.beem.africa/v1/send")
        self.username = config["username"]
        self.password = config["password"]
        self.sender_id = config.get("sender_id", "HubiApp")

    def send(self, phone: str, message: str) -> None:
        body = {
            "source_addr": self.sender_id,
            "schedule_time": "",
            "encoding": 0,
            "message": message,
            "recipients": [{"recipient_id": 1, "dest_addr": phone}],
        }

        try:
            response = requests.post(
                url=self.url,
                auth=(self.username, self.password),
                json=body,
                timeout=30,
            )
            response.raise_for_status()
            result = response.json()

            if result.get("successful"):
                logger.info(f"Beem SMS sent to {phone}: request_id={result.get('request_id')}")
            else:
                logger.error(f"Beem SMS failed for {phone}: {result}")
                raise RuntimeError(f"Beem SMS failed: {result.get('message', 'Unknown error')}")

        except requests.RequestException as e:
            logger.error(f"Beem SMS request failed for {phone}: {e}")
            raise
