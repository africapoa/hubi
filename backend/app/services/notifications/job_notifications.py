"""
Job-related notification helpers.
Sends push notifications and WebSocket events when job status changes.
"""
import logging
from typing import Optional

from sqlalchemy.orm import Session

from app.models.job import Job, JobStatus
from app.models.user import User
from app.services.notifications import get_notification_provider
from app.services.notifications.base import NotificationPayload
from app.services.websocket import publish_event_sync, WebSocketEvent, EventType

logger = logging.getLogger(__name__)


# Notification messages in Swahili
NOTIFICATION_MESSAGES = {
    # Provider actions -> Customer receives
    "accepted": {
        "title": "Ombi Limekubaliwa! ✓",
        "body": "{provider_name} amekubali ombi lako la {service}",
    },
    "rejected": {
        "title": "Ombi Limekataliwa",
        "body": "{provider_name} amekataa ombi lako la {service}",
    },
    "in_progress": {
        "title": "Kazi Imeanza! 🔧",
        "body": "{provider_name} ameanza kufanya {service}",
    },
    "completed": {
        "title": "Kazi Imekamilika! ✓",
        "body": "{provider_name} amekamilisha {service}. Tafadhali toa tathmini.",
    },
    # Customer actions -> Provider receives
    "new_request": {
        "title": "Ombi Jipya! 📱",
        "body": "{customer_name} anataka {service}",
    },
    "cancelled_by_customer": {
        "title": "Ombi Limefutwa",
        "body": "{customer_name} amefuta ombi la {service}",
    },
}


def notify_job_status_change(
    db: Session,
    job: Job,
    old_status: JobStatus,
    new_status: JobStatus,
    actor_user: User,
) -> bool:
    """
    Send notification when job status changes.
    Sends both FCM push and WebSocket event.

    Args:
        db: Database session
        job: The job that changed
        old_status: Previous status
        new_status: New status
        actor_user: User who made the change (provider or customer)

    Returns:
        True if notification was sent successfully
    """
    # Determine recipient and message based on who made the change
    is_provider_action = actor_user.id == job.provider_id

    if is_provider_action:
        # Provider changed status -> notify customer
        recipient = db.query(User).filter(User.id == job.customer_id).first()
        provider = actor_user
        message_key = new_status.value
        recipient_id = job.customer_id
    else:
        # Customer changed status -> notify provider
        recipient = db.query(User).filter(User.id == job.provider_id).first()
        customer = actor_user
        if new_status == JobStatus.CANCELLED:
            message_key = "cancelled_by_customer"
        else:
            message_key = "new_request"
        recipient_id = job.provider_id

    # Send WebSocket event to recipient (works even without FCM token)
    _send_websocket_event(
        user_id=recipient_id,
        event_type=EventType.JOB_STATUS_CHANGED,
        job=job,
        extra_data={
            "old_status": old_status.value,
            "new_status": new_status.value,
        }
    )

    if not recipient or not recipient.fcm_token:
        logger.info(f"No FCM token for user {recipient.id if recipient else 'unknown'}, skipping FCM notification")
        return False

    # Get message template
    message_template = NOTIFICATION_MESSAGES.get(message_key)
    if not message_template:
        logger.warning(f"No notification template for status: {message_key}")
        return False

    # Format message
    if is_provider_action:
        title = message_template["title"]
        body = message_template["body"].format(
            provider_name=provider.name or "Mtoa huduma",
            service=job.title or "huduma",
        )
    else:
        title = message_template["title"]
        body = message_template["body"].format(
            customer_name=customer.name or "Mteja",
            service=job.title or "huduma",
        )

    # Create payload with job data for app navigation
    payload = NotificationPayload(
        title=title,
        body=body,
        data={
            "type": "job_status_change",
            "job_id": str(job.id),
            "status": new_status.value,
        }
    )

    # Send notification
    provider = get_notification_provider()
    success = provider.send_to_token(recipient.fcm_token, payload)

    if success:
        logger.info(f"Notification sent for job {job.id} status change to {new_status.value}")
    else:
        logger.warning(f"Failed to send notification for job {job.id}")

    return success


def notify_new_booking_request(db: Session, job: Job) -> bool:
    """
    Send notification to provider when customer creates a new booking.
    Sends both FCM push and WebSocket event.
    """
    provider = db.query(User).filter(User.id == job.provider_id).first()
    customer = db.query(User).filter(User.id == job.customer_id).first()

    # Send WebSocket event (works even without FCM token)
    _send_websocket_event(
        user_id=job.provider_id,
        event_type=EventType.JOB_CREATED,
        job=job,
        extra_data={
            "customer_name": customer.name if customer else "Mteja",
        }
    )

    if not provider or not provider.fcm_token:
        logger.info(f"No FCM token for provider {job.provider_id}, skipping FCM notification")
        return False

    message_template = NOTIFICATION_MESSAGES["new_request"]
    payload = NotificationPayload(
        title=message_template["title"],
        body=message_template["body"].format(
            customer_name=customer.name if customer else "Mteja",
            service=job.title or "huduma",
        ),
        data={
            "type": "new_booking_request",
            "job_id": str(job.id),
        }
    )

    notification_provider = get_notification_provider()
    return notification_provider.send_to_token(provider.fcm_token, payload)


def _send_websocket_event(user_id: int, event_type: EventType, job: Job, extra_data: dict = None):
    """
    Send WebSocket event to a user via Redis pub/sub.
    Uses sync Redis client - safe to call from sync contexts.
    """
    # Formatted job ID (HB000001 style) used by Android app
    formatted_job_id = f"HB{job.id:06d}"

    event = WebSocketEvent(
        type=event_type,
        job_id=str(job.id),
        data={
            "job_id": job.id,
            "public_id": job.public_id,
            "formatted_job_id": formatted_job_id,  # For Android app matching
            "status": job.status.value,
            "title": job.title,
            **(extra_data or {})
        }
    )
    # Use sync publish - this publishes to Redis which the async listeners pick up
    publish_event_sync([user_id], event)
