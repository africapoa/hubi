"""Add public_id to users for URL-safe provider references

Revision ID: 0008
Revises: 0007
Create Date: 2025-12-06
"""

from alembic import op
import sqlalchemy as sa
import secrets


revision = "0008"
down_revision = "0007"
branch_labels = None
depends_on = None


def generate_public_id(length: int = 8) -> str:
    """Generate a URL-safe random ID."""
    alphabet = "23456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz"
    return "".join(secrets.choice(alphabet) for _ in range(length))


def upgrade() -> None:
    # Add column as nullable first
    op.add_column("users", sa.Column("public_id", sa.String(12), nullable=True))

    # Generate public_ids for existing users
    connection = op.get_bind()
    users = connection.execute(sa.text("SELECT id FROM users")).fetchall()
    for user in users:
        public_id = generate_public_id()
        connection.execute(
            sa.text("UPDATE users SET public_id = :public_id WHERE id = :user_id"),
            {"public_id": public_id, "user_id": user[0]}
        )

    # Make column NOT NULL and add unique index
    op.alter_column("users", "public_id", nullable=False)
    op.create_index("ix_users_public_id", "users", ["public_id"], unique=True)


def downgrade() -> None:
    op.drop_index("ix_users_public_id", table_name="users")
    op.drop_column("users", "public_id")
