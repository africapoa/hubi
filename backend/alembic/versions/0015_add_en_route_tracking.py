"""Add en route and arrival tracking fields

Revision ID: 0015
Revises: 0014
Create Date: 2024-12-09
"""
from alembic import op
import sqlalchemy as sa

revision = "0015"
down_revision = "0014"
branch_labels = None
depends_on = None


def upgrade() -> None:
    # Add en route and arrival tracking fields
    op.add_column('jobs', sa.Column('en_route_at', sa.DateTime(), nullable=True))
    op.add_column('jobs', sa.Column('arrived_at', sa.DateTime(), nullable=True))
    op.add_column('jobs', sa.Column('service_model', sa.String(20), server_default='home_visit', nullable=True))

    # Add traveler location for distance calculation
    op.add_column('jobs', sa.Column('traveler_lat', sa.String(64), nullable=True))
    op.add_column('jobs', sa.Column('traveler_lng', sa.String(64), nullable=True))

    # Add new status values to jobstatus enum
    op.execute("ALTER TYPE jobstatus ADD VALUE IF NOT EXISTS 'en_route'")
    op.execute("ALTER TYPE jobstatus ADD VALUE IF NOT EXISTS 'arrived'")


def downgrade() -> None:
    op.drop_column('jobs', 'traveler_lng')
    op.drop_column('jobs', 'traveler_lat')
    op.drop_column('jobs', 'service_model')
    op.drop_column('jobs', 'arrived_at')
    op.drop_column('jobs', 'en_route_at')
    # Note: PostgreSQL doesn't easily support removing enum values
