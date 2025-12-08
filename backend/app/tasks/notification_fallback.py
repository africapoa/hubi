"""Celery task to send SMS fallback for undelivered critical notifications."""
from datetime import datetime, timedelta

from loguru import logger

from sqlalchemy.orm import Session

from app.db import SessionLocal
from app.models.job import Job
from app.models.notification import PushNotification
from app.models.user import User
from app.services.sms import get_sms_provider
from app.tasks.celery_app import app


def _build_deep_link(notification: PushNotification, db: Session) -> str | None:
    """Build a clickable HTTPS deep link URL based on notification type and data."""
    notification_type = notification.notification_type
    data = notification.data or {}
    base_url = "https://hubi.africapoa.com"

    # Job-related notifications - use public_id instead of internal id
    if notification_type in ("job_status", "new_booking", "booking_accepted", "booking_completed"):
        job_id = data.get("job_id")
        if job_id:
            job = db.query(Job).filter(Job.id == job_id).first()
            if job and job.public_id:
                return f"{base_url}/j/{job.public_id}"
        return f"{base_url}/j/bookings"

    # Provider-related notifications
    if notification_type == "new_review":
        return f"{base_url}/p/reviews"

    if notification_type == "provider_verified":
        return f"{base_url}/p/dashboard"

    # Message notifications
    if notification_type == "new_message":
        return f"{base_url}/j/messages"

    # Default - just the website
    return base_url


@app.task
def check_undelivered_notifications() -> dict:
    """
    Check for critical notifications that haven't been acknowledged
    and send SMS fallback.

    This task should run every 2-3 minutes via Celery Beat.
    """
    db = SessionLocal()
    sms_provider = get_sms_provider()

    try:
        # Find critical notifications sent more than 5 minutes ago
        # that haven't been delivered and haven't had SMS sent
        cutoff_time = datetime.utcnow() - timedelta(minutes=5)

        undelivered = db.query(PushNotification).filter(
            PushNotification.is_critical == True,
            PushNotification.delivered_at == None,
            PushNotification.sms_fallback_sent == False,
            PushNotification.fcm_sent_at != None,
            PushNotification.fcm_sent_at < cutoff_time,
        ).all()

        sent_count = 0
        failed_count = 0

        for notification in undelivered:
            # Get user's phone number
            user = db.query(User).filter(User.id == notification.user_id).first()
            if not user or not user.phone:
                logger.warning(f"Cannot send SMS fallback for notification {notification.id}: no phone number")
                continue

            # Build deep link based on notification type
            deep_link = _build_deep_link(notification, db)

            # Send SMS with deep link
            if deep_link:
                message = f"{notification.title}: {notification.body}\nFungua: {deep_link}"
            else:
                message = f"{notification.title}: {notification.body}"

            try:
                sms_provider.send(user.phone, message)
                notification.sms_fallback_sent = True
                notification.sms_sent_at = datetime.utcnow()
                sent_count += 1
                logger.info(f"SMS fallback sent for notification {notification.id} to {user.phone}")
            except Exception as e:
                failed_count += 1
                logger.error(f"Failed to send SMS fallback for notification {notification.id}: {e}")

        db.commit()

        result = {
            "checked": len(undelivered),
            "sms_sent": sent_count,
            "sms_failed": failed_count,
        }
        logger.info(f"Notification fallback check complete: {result}")
        return result

    except Exception as e:
        logger.error(f"Error in notification fallback task: {e}")
        raise
    finally:
        db.close()
