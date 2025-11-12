"""Make email nullable for OTP auth

Revision ID: 0004_make_email_nullable
Revises: 0003_add_otp_auth_provider
Create Date: 2025-11-12 08:27:00
"""

from alembic import op
import sqlalchemy as sa


revision = "0004_make_email_nullable"
down_revision = "0003_add_otp_auth_provider"
branch_labels = None
depends_on = None


def upgrade() -> None:
    # Make email nullable
    op.alter_column("users", "email", existing_type=sa.String(length=255), nullable=True)

    # Drop the unique constraint on email since it can now be null
    op.drop_constraint("users_email_key", "users", type_="unique")

    # Create a partial unique index that only applies to non-null emails
    op.create_index(
        "ix_users_email_unique",
        "users",
        ["email"],
        unique=True,
        postgresql_where=sa.text("email IS NOT NULL")
    )


def downgrade() -> None:
    op.drop_index("ix_users_email_unique", table_name="users")
    op.create_unique_constraint("users_email_key", "users", ["email"])
    op.alter_column("users", "email", existing_type=sa.String(length=255), nullable=False)
