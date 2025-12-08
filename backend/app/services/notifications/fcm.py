import json
import logging
import os

import requests
from google.auth.transport.requests import Request as AuthRequest
from google.oauth2 import service_account

from app.services.notifications.base import NotificationPayload, NotificationProvider

logger = logging.getLogger(__name__)

# FCM HTTP v1 API endpoint
FCM_API_URL = "https://fcm.googleapis.com/v1/projects/{project_id}/messages:send"
FCM_SCOPES = ["https://www.googleapis.com/auth/firebase.messaging"]


class FCMNotificationProvider(NotificationProvider):
    """Firebase Cloud Messaging provider using REST API (no SDK needed)."""

    def __init__(self):
        self._initialized = False
        self._credentials = None
        self._project_id = None

        cred_path = os.getenv("FIREBASE_CREDENTIALS_PATH")
        print(f"[FCM] Initializing FCM provider, credentials path: {cred_path}")
        if not cred_path or not os.path.exists(cred_path):
            print(f"[FCM] ERROR: Firebase credentials not found at: {cred_path}")
            logger.warning(f"Firebase credentials not found at: {cred_path}")
            return

        try:
            # Load service account credentials
            self._credentials = service_account.Credentials.from_service_account_file(
                cred_path, scopes=FCM_SCOPES
            )
            # Extract project_id from credentials file
            with open(cred_path) as f:
                cred_data = json.load(f)
                self._project_id = cred_data.get("project_id")

            if self._project_id:
                self._initialized = True
                logger.info(f"FCM initialized for project: {self._project_id}")
            else:
                logger.error("No project_id found in credentials file")
        except Exception as e:
            logger.error(f"Failed to initialize FCM: {e}")

    def _get_access_token(self) -> str | None:
        """Get a fresh OAuth2 access token."""
        if not self._credentials:
            return None
        # Refresh if needed
        if not self._credentials.valid:
            self._credentials.refresh(AuthRequest())
        return self._credentials.token

    def send_to_token(self, token: str, payload: NotificationPayload) -> bool:
        print(f"[FCM] send_to_token called, initialized={self._initialized}")
        if not self._initialized:
            print("[FCM] ERROR: FCM not initialized, cannot send notification")
            logger.error("FCM not initialized, cannot send notification")
            return False

        try:
            access_token = self._get_access_token()
            if not access_token:
                logger.error("Failed to get FCM access token")
                return False

            url = FCM_API_URL.format(project_id=self._project_id)
            headers = {
                "Authorization": f"Bearer {access_token}",
                "Content-Type": "application/json",
            }

            # Build FCM message
            message = {
                "message": {
                    "token": token,
                    "notification": {
                        "title": payload.title,
                        "body": payload.body,
                    },
                }
            }
            # Add data payload if present
            if payload.data:
                message["message"]["data"] = {k: str(v) for k, v in payload.data.items()}

            print(f"[FCM] Sending to URL: {url}")
            print(f"[FCM] Message: {message}")
            response = requests.post(url, headers=headers, json=message, timeout=10)

            print(f"[FCM] Response status: {response.status_code}")
            print(f"[FCM] Response body: {response.text}")
            if response.status_code == 200:
                logger.info(f"FCM notification sent: {response.json().get('name')}")
                return True
            else:
                logger.error(f"FCM error {response.status_code}: {response.text}")
                return False

        except Exception as e:
            logger.error(f"FCM notification failed: {e}")
            return False

    def send_to_tokens(self, tokens: list[str], payload: NotificationPayload) -> dict:
        """Send to multiple tokens (one by one for HTTP v1 API)."""
        if not self._initialized:
            logger.error("FCM not initialized")
            return {"success_count": 0, "failure_count": len(tokens)}

        if not tokens:
            return {"success_count": 0, "failure_count": 0}

        success = 0
        failure = 0
        for token in tokens:
            if self.send_to_token(token, payload):
                success += 1
            else:
                failure += 1

        logger.info(f"FCM multicast: {success} success, {failure} failed")
        return {"success_count": success, "failure_count": failure}
