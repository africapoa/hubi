"""Add auth provider metadata and allow null phone

Revision ID: 0002_add_google_auth_provider
Revises: 0001_initial_schema
Create Date: 2025-11-08 08:15:00
"""

from alembic import op
import sqlalchemy as sa


revision = "0002_add_google_auth_provider"
down_revision = "0001_initial_schema"
branch_labels = None
depends_on = None


def upgrade() -> None:
    auth_provider_enum = sa.Enum(
        "password", "google", name="authprovider", create_type=False
    )
    bind = op.get_bind()
    auth_provider_enum.create(bind, checkfirst=True)

    op.add_column(
        "users",
        sa.Column(
            "auth_provider",
            sa.Enum("password", "google", name="authprovider", create_type=False),
            nullable=False,
            server_default="password",
        ),
    )
    op.add_column("users", sa.Column("provider_subject", sa.String(length=255), nullable=True))
    op.create_index(
        "ix_users_auth_provider_subject",
        "users",
        ["auth_provider", "provider_subject"],
        unique=True,
    )

    op.alter_column("users", "phone", existing_type=sa.String(length=32), nullable=True)


def downgrade() -> None:
    op.alter_column("users", "phone", existing_type=sa.String(length=32), nullable=False)
    op.drop_index("ix_users_auth_provider_subject", table_name="users")
    op.drop_column("users", "provider_subject")
    op.drop_column("users", "auth_provider")
    sa.Enum(name="authprovider").drop(op.get_bind(), checkfirst=True)
