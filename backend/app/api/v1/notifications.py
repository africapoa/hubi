from fastapi import APIRouter, Depends
from pydantic import BaseModel
from sqlalchemy.orm import Session

from app import deps
from app.models.user import User

router = APIRouter(prefix="/notifications", tags=["notifications"])


class NotificationSettings(BaseModel):
    push_enabled: bool = True
    email_enabled: bool = False
    sms_enabled: bool = False
    booking_updates: bool = True
    promotions: bool = True
    new_messages: bool = True
    provider_nearby: bool = False


class NotificationSettingsUpdate(BaseModel):
    push_enabled: bool | None = None
    email_enabled: bool | None = None
    sms_enabled: bool | None = None
    booking_updates: bool | None = None
    promotions: bool | None = None
    new_messages: bool | None = None
    provider_nearby: bool | None = None


@router.get("/settings", response_model=NotificationSettings)
def get_notification_settings(
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Get user's notification settings"""
    settings = db.execute(
        """
        SELECT
            push_enabled,
            email_enabled,
            sms_enabled,
            booking_updates,
            promotions,
            new_messages,
            provider_nearby
        FROM notification_settings
        WHERE user_id = :user_id
        """,
        {"user_id": current_user.id}
    ).mappings().first()

    if not settings:
        # Create default settings if they don't exist
        db.execute(
            """
            INSERT INTO notification_settings (user_id)
            VALUES (:user_id)
            """,
            {"user_id": current_user.id}
        )
        db.commit()

        # Return defaults
        return NotificationSettings()

    return NotificationSettings(**settings)


@router.put("/settings", response_model=NotificationSettings)
def update_notification_settings(
    payload: NotificationSettingsUpdate,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Update user's notification settings"""
    # First ensure settings exist
    existing = db.execute(
        "SELECT id FROM notification_settings WHERE user_id = :user_id",
        {"user_id": current_user.id}
    ).first()

    if not existing:
        # Create default settings
        db.execute(
            "INSERT INTO notification_settings (user_id) VALUES (:user_id)",
            {"user_id": current_user.id}
        )
        db.commit()

    # Build update query dynamically based on provided fields
    updates = {}
    if payload.push_enabled is not None:
        updates["push_enabled"] = payload.push_enabled
    if payload.email_enabled is not None:
        updates["email_enabled"] = payload.email_enabled
    if payload.sms_enabled is not None:
        updates["sms_enabled"] = payload.sms_enabled
    if payload.booking_updates is not None:
        updates["booking_updates"] = payload.booking_updates
    if payload.promotions is not None:
        updates["promotions"] = payload.promotions
    if payload.new_messages is not None:
        updates["new_messages"] = payload.new_messages
    if payload.provider_nearby is not None:
        updates["provider_nearby"] = payload.provider_nearby

    if updates:
        set_clause = ", ".join([f"{k} = :{k}" for k in updates.keys()])
        db.execute(
            f"UPDATE notification_settings SET {set_clause}, updated_at = now() WHERE user_id = :user_id",
            {**updates, "user_id": current_user.id}
        )
        db.commit()

    # Return updated settings
    return get_notification_settings(db, current_user)
