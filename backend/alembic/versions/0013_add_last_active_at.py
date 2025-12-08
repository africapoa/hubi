"""Add last_active_at column to users table

Revision ID: 0013
Revises: 0012
Create Date: 2024-12-08

"""
from alembic import op
import sqlalchemy as sa


# revision identifiers, used by Alembic.
revision = '0013'
down_revision = '0012'
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column('users', sa.Column('last_active_at', sa.DateTime(), nullable=True))


def downgrade() -> None:
    op.drop_column('users', 'last_active_at')
