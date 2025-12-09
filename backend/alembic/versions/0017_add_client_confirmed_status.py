"""Add client_confirmed status to JobStatus enum

Revision ID: 0017
Revises: 0016
Create Date: 2024-12-09 14:30:00.000000

"""
from alembic import op

# revision identifiers, used by Alembic.
revision = '0017'
down_revision = '0016'
branch_labels = None
depends_on = None


def upgrade():
    # Add new 'client_confirmed' value to jobstatus enum
    # This is the intermediate status between provider_completed and completed
    op.execute("ALTER TYPE jobstatus ADD VALUE IF NOT EXISTS 'client_confirmed' AFTER 'provider_completed'")


def downgrade():
    # PostgreSQL doesn't support removing enum values
    # To properly downgrade, would need to recreate the type
    pass
