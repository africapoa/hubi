"""Add public_id to jobs for URL-safe job references

Revision ID: 0011
Revises: 0010
Create Date: 2025-12-07
"""

from alembic import op
import sqlalchemy as sa
import secrets


revision = "0011"
down_revision = "0010_push_notifications"
branch_labels = None
depends_on = None


def generate_job_public_id(length: int = 10) -> str:
    """Generate a URL-safe random ID for jobs."""
    alphabet = "23456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz"
    return "".join(secrets.choice(alphabet) for _ in range(length))


def upgrade() -> None:
    # Add column as nullable first
    op.add_column("jobs", sa.Column("public_id", sa.String(12), nullable=True))

    # Generate public_ids for existing jobs
    connection = op.get_bind()
    jobs = connection.execute(sa.text("SELECT id FROM jobs")).fetchall()
    for job in jobs:
        public_id = generate_job_public_id()
        connection.execute(
            sa.text("UPDATE jobs SET public_id = :public_id WHERE id = :job_id"),
            {"public_id": public_id, "job_id": job[0]}
        )

    # Make column NOT NULL and add unique index
    op.alter_column("jobs", "public_id", nullable=False)
    op.create_index("ix_jobs_public_id", "jobs", ["public_id"], unique=True)


def downgrade() -> None:
    op.drop_index("ix_jobs_public_id", table_name="jobs")
    op.drop_column("jobs", "public_id")
