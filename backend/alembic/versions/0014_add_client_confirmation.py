"""Add client confirmation fields to jobs

Revision ID: 0014
Revises: 0013_add_last_active_at
Create Date: 2024-12-08
"""
from alembic import op
import sqlalchemy as sa

revision = "0014"
down_revision = "0013"
branch_labels = None
depends_on = None


def upgrade() -> None:
    # Add client confirmation tracking fields
    op.add_column('jobs', sa.Column('client_confirmed_at', sa.DateTime(), nullable=True))
    op.add_column('jobs', sa.Column('provider_completed_at', sa.DateTime(), nullable=True))

    # Update the jobstatus enum to include new statuses
    # PostgreSQL requires explicit enum type management
    op.execute("ALTER TYPE jobstatus ADD VALUE IF NOT EXISTS 'provider_completed'")
    op.execute("ALTER TYPE jobstatus ADD VALUE IF NOT EXISTS 'disputed'")


def downgrade() -> None:
    op.drop_column('jobs', 'provider_completed_at')
    op.drop_column('jobs', 'client_confirmed_at')
    # Note: PostgreSQL doesn't easily support removing enum values
