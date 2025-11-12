"""Add OTP auth provider

Revision ID: 0003_add_otp_auth_provider
Revises: 0002_add_google_auth_provider
Create Date: 2025-11-12 08:25:00
"""

from alembic import op
import sqlalchemy as sa


revision = "0003_add_otp_auth_provider"
down_revision = "0002_add_google_auth_provider"
branch_labels = None
depends_on = None


def upgrade() -> None:
    # Add 'otp' to the authprovider enum
    op.execute("ALTER TYPE authprovider ADD VALUE 'otp'")


def downgrade() -> None:
    # Note: PostgreSQL doesn't support removing enum values directly
    # You would need to recreate the enum type if you want to remove it
    pass
