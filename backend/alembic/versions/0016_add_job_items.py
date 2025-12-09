"""Add job_items table for subservice tracking

Revision ID: 0016
Revises: 0015
Create Date: 2024-12-09
"""
from alembic import op
import sqlalchemy as sa

revision = "0016"
down_revision = "0015"
branch_labels = None
depends_on = None


def upgrade() -> None:
    # Create jobitemstatus enum if it doesn't exist
    op.execute("DO $$ BEGIN CREATE TYPE jobitemstatus AS ENUM ('pending', 'in_progress', 'completed'); EXCEPTION WHEN duplicate_object THEN null; END $$;")

    # Create job_items table if it doesn't exist
    op.execute("""
        CREATE TABLE IF NOT EXISTS job_items (
            id SERIAL PRIMARY KEY,
            job_id INTEGER NOT NULL REFERENCES jobs(id) ON DELETE CASCADE,
            name VARCHAR(255) NOT NULL,
            price INTEGER DEFAULT 0,
            status jobitemstatus DEFAULT 'pending',
            completed_at TIMESTAMP,
            created_at TIMESTAMP DEFAULT NOW()
        )
    """)

    # Create index for faster queries
    op.execute("CREATE INDEX IF NOT EXISTS ix_job_items_job_id ON job_items (job_id)")


def downgrade() -> None:
    op.drop_index('ix_job_items_job_id')
    op.drop_table('job_items')
    op.execute("DROP TYPE IF EXISTS jobitemstatus")
