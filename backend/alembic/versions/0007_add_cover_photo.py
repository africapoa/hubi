"""Add cover photo URL to users and provider_profiles

Revision ID: 0007_add_cover_photo
Revises: 0006_add_service_offerings
Create Date: 2025-12-06
"""

from alembic import op
import sqlalchemy as sa


revision = "0007"
down_revision = "0006"
branch_labels = None
depends_on = None


def upgrade() -> None:
    # Add cover_photo_url to users table
    op.add_column("users", sa.Column("cover_photo_url", sa.String(512), nullable=True))

    # Add cover_photo_url to provider_profiles table
    op.add_column("provider_profiles", sa.Column("cover_photo_url", sa.String(512), nullable=True))


def downgrade() -> None:
    op.drop_column("provider_profiles", "cover_photo_url")
    op.drop_column("users", "cover_photo_url")
