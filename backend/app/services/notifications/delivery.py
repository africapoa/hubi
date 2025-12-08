"""Notification delivery service with tracking and SMS fallback."""
from datetime import datetime
from typing import Optional

from loguru import logger
from sqlalchemy.orm import Session

from app.models.notification import PushNotification
from app.models.user import User
from app.services.notifications import get_notification_provider
from app.services.notifications.base import NotificationPayload
from app.services.sms import get_sms_provider


class NotificationDeliveryService:
    """Service for sending notifications with delivery tracking."""

    def __init__(self, db: Session):
        self.db = db
        self.fcm_provider = get_notification_provider()
        self.sms_provider = get_sms_provider()

    def send_notification(
        self,
        user: User,
        title: str,
        body: str,
        notification_type: str,
        reference_id: Optional[int] = None,
        data: Optional[dict] = None,
        is_critical: bool = False,
    ) -> Optional[PushNotification]:
        """
        Send a push notification and track it in the database.

        Args:
            user: Target user
            title: Notification title
            body: Notification body
            notification_type: Type (job_status, booking, promo, etc.)
            reference_id: Related entity ID (job_id, booking_id)
            data: Additional data payload
            is_critical: If True, will trigger SMS fallback if undelivered

        Returns:
            PushNotification record if sent, None if user has no FCM token
        """
        if not user.fcm_token:
            logger.warning(f"User {user.id} has no FCM token, skipping push notification")
            # For critical notifications without FCM token, send SMS directly
            if is_critical and user.phone:
                self._send_sms(user.phone, title, body)
            return None

        # Create notification record
        notification = PushNotification(
            user_id=user.id,
            title=title,
            body=body,
            notification_type=notification_type,
            reference_id=reference_id,
            data=data or {},
            is_critical=is_critical,
        )
        self.db.add(notification)
        self.db.flush()  # Get the ID

        # Prepare FCM payload with notification_id for ACK
        payload_data = {
            "notification_id": str(notification.id),
            "type": notification_type,
            **(data or {}),
        }
        if reference_id:
            payload_data["reference_id"] = str(reference_id)

        fcm_payload = NotificationPayload(
            title=title,
            body=body,
            data=payload_data,
        )

        # Send via FCM
        success = self.fcm_provider.send_to_token(user.fcm_token, fcm_payload)

        if success:
            notification.fcm_sent_at = datetime.utcnow()
            # Extract message ID from FCM response if available
            # (would need to modify FCM provider to return this)
            logger.info(f"Push notification {notification.id} sent to user {user.id}")
        else:
            logger.error(f"Failed to send push notification {notification.id} to user {user.id}")
            # For critical notifications, send SMS immediately on FCM failure
            if is_critical and user.phone:
                self._send_sms_fallback(notification, user.phone)

        self.db.commit()
        return notification

    def acknowledge_notification(self, notification_id: int, user_id: int) -> bool:
        """
        Mark a notification as delivered (ACK from app).

        Returns True if acknowledged, False if not found or already acknowledged.
        """
        notification = self.db.query(PushNotification).filter(
            PushNotification.id == notification_id,
            PushNotification.user_id == user_id,
        ).first()

        if not notification:
            logger.warning(f"Notification {notification_id} not found for user {user_id}")
            return False

        if notification.delivered_at:
            logger.debug(f"Notification {notification_id} already acknowledged")
            return True

        notification.delivered_at = datetime.utcnow()
        self.db.commit()
        logger.info(f"Notification {notification_id} acknowledged by user {user_id}")
        return True

    def _send_sms(self, phone: str, title: str, body: str, deep_link: Optional[str] = None) -> None:
        """Send SMS notification with optional deep link."""
        if deep_link:
            message = f"{title}: {body}\nBonyeza: {deep_link}"
        else:
            message = f"{title}: {body}"
        try:
            self.sms_provider.send(phone, message)
            logger.info(f"SMS notification sent to {phone}")
        except Exception as e:
            logger.error(f"Failed to send SMS to {phone}: {e}")

    def _send_sms_fallback(self, notification: PushNotification, phone: str) -> None:
        """Send SMS fallback for a notification."""
        message = f"{notification.title}: {notification.body}"
        try:
            self.sms_provider.send(phone, message)
            notification.sms_fallback_sent = True
            notification.sms_sent_at = datetime.utcnow()
            logger.info(f"SMS fallback sent for notification {notification.id}")
        except Exception as e:
            logger.error(f"Failed to send SMS fallback for notification {notification.id}: {e}")


def send_job_status_notification(
    db: Session,
    user: User,
    job_id: int,
    status: str,
    message: str,
) -> Optional[PushNotification]:
    """
    Send a job status change notification (always critical).
    """
    service = NotificationDeliveryService(db)

    title = "Hali ya Kazi Imebadilika"  # Job Status Changed
    body = message

    return service.send_notification(
        user=user,
        title=title,
        body=body,
        notification_type="job_status",
        reference_id=job_id,
        data={"job_id": str(job_id), "status": status},
        is_critical=True,
    )


def send_booking_notification(
    db: Session,
    user: User,
    job_id: int,
    message: str,
) -> Optional[PushNotification]:
    """
    Send a new booking request notification to provider (critical).
    """
    service = NotificationDeliveryService(db)

    title = "Ombi Jipya la Huduma"  # New Service Request
    body = message

    return service.send_notification(
        user=user,
        title=title,
        body=body,
        notification_type="new_booking",
        reference_id=job_id,
        data={"job_id": str(job_id)},
        is_critical=True,
    )
