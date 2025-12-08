"""Add FCM token to users table

Revision ID: 0009
Revises: 0008
Create Date: 2025-12-07

"""
from alembic import op
import sqlalchemy as sa


# revision identifiers, used by Alembic.
revision = '0009'
down_revision = '0008'
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column('users', sa.Column('fcm_token', sa.String(512), nullable=True))


def downgrade() -> None:
    op.drop_column('users', 'fcm_token')
