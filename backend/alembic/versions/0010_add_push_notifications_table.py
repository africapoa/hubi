"""Add push_notifications table for delivery tracking

Revision ID: 0010_push_notifications
Revises: 0009_add_fcm_token
Create Date: 2025-12-07
"""
from alembic import op
import sqlalchemy as sa


revision = "0010_push_notifications"
down_revision = "0009"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "push_notifications",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("user_id", sa.Integer(), sa.ForeignKey("users.id", ondelete="CASCADE"), nullable=False),
        sa.Column("title", sa.String(255), nullable=False),
        sa.Column("body", sa.Text(), nullable=False),
        sa.Column("notification_type", sa.String(50), nullable=False),  # job_status, booking, promo, etc.
        sa.Column("reference_id", sa.Integer(), nullable=True),  # job_id, booking_id, etc.
        sa.Column("data", sa.JSON(), nullable=True),  # Additional payload data
        sa.Column("is_critical", sa.Boolean(), nullable=False, server_default=sa.text("false")),
        sa.Column("fcm_message_id", sa.String(255), nullable=True),  # FCM response message ID
        sa.Column("fcm_sent_at", sa.DateTime(), nullable=True),
        sa.Column("delivered_at", sa.DateTime(), nullable=True),  # Set when app sends ACK
        sa.Column("sms_fallback_sent", sa.Boolean(), nullable=False, server_default=sa.text("false")),
        sa.Column("sms_sent_at", sa.DateTime(), nullable=True),
        sa.Column("created_at", sa.DateTime(), nullable=False, server_default=sa.text("now()")),
    )
    op.create_index("ix_push_notifications_user_id", "push_notifications", ["user_id"])
    op.create_index("ix_push_notifications_type", "push_notifications", ["notification_type"])
    op.create_index("ix_push_notifications_critical_undelivered", "push_notifications",
                    ["is_critical", "delivered_at", "sms_fallback_sent"],
                    postgresql_where=sa.text("is_critical = true AND delivered_at IS NULL AND sms_fallback_sent = false"))


def downgrade() -> None:
    op.drop_index("ix_push_notifications_critical_undelivered", table_name="push_notifications")
    op.drop_index("ix_push_notifications_type", table_name="push_notifications")
    op.drop_index("ix_push_notifications_user_id", table_name="push_notifications")
    op.drop_table("push_notifications")
