"""Add favorites and notification settings tables

Revision ID: 0005_add_favorites_and_notifications
Revises: 0004_make_email_nullable
Create Date: 2025-11-13 12:00:00
"""
from alembic import op
import sqlalchemy as sa


revision = "0005_favorites_notifications"
down_revision = "0004_make_email_nullable"
branch_labels = None
depends_on = None


def upgrade() -> None:
    # Create favorites table
    op.create_table(
        "favorites",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("user_id", sa.Integer(), sa.ForeignKey("users.id", ondelete="CASCADE"), nullable=False),
        sa.Column("provider_id", sa.Integer(), sa.ForeignKey("users.id", ondelete="CASCADE"), nullable=False),
        sa.Column("created_at", sa.DateTime(), nullable=True, server_default=sa.text("now()")),
    )
    op.create_index("ix_favorites_user_id", "favorites", ["user_id"])
    op.create_index("ix_favorites_provider_id", "favorites", ["provider_id"])
    # Unique constraint: a user can favorite a provider only once
    op.create_unique_constraint("uq_favorites_user_provider", "favorites", ["user_id", "provider_id"])

    # Create notification_settings table
    op.create_table(
        "notification_settings",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("user_id", sa.Integer(), sa.ForeignKey("users.id", ondelete="CASCADE"), nullable=False, unique=True),
        sa.Column("push_enabled", sa.Boolean(), nullable=False, server_default=sa.text("true")),
        sa.Column("email_enabled", sa.Boolean(), nullable=False, server_default=sa.text("false")),
        sa.Column("sms_enabled", sa.Boolean(), nullable=False, server_default=sa.text("false")),
        sa.Column("booking_updates", sa.Boolean(), nullable=False, server_default=sa.text("true")),
        sa.Column("promotions", sa.Boolean(), nullable=False, server_default=sa.text("true")),
        sa.Column("new_messages", sa.Boolean(), nullable=False, server_default=sa.text("true")),
        sa.Column("provider_nearby", sa.Boolean(), nullable=False, server_default=sa.text("false")),
        sa.Column("created_at", sa.DateTime(), nullable=True, server_default=sa.text("now()")),
        sa.Column("updated_at", sa.DateTime(), nullable=True, server_default=sa.text("now()")),
    )
    op.create_index("ix_notification_settings_user_id", "notification_settings", ["user_id"])


def downgrade() -> None:
    op.drop_index("ix_notification_settings_user_id", table_name="notification_settings")
    op.drop_table("notification_settings")

    op.drop_constraint("uq_favorites_user_provider", "favorites")
    op.drop_index("ix_favorites_provider_id", table_name="favorites")
    op.drop_index("ix_favorites_user_id", table_name="favorites")
    op.drop_table("favorites")
