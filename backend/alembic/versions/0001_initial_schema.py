"""Initial database schema

Revision ID: 0001_initial_schema
Revises:
Create Date: 2024-03-16 00:00:00
"""
from alembic import op
import sqlalchemy as sa
from sqlalchemy.dialects import postgresql


revision = "0001_initial_schema"
down_revision = None
branch_labels = None
depends_on = None


def upgrade() -> None:
    bind = op.get_bind()

    user_role_enum = postgresql.ENUM("customer", "provider", "admin", name="userrole", create_type=False)
    kyc_status_enum = postgresql.ENUM("pending", "approved", "rejected", name="kycstatus", create_type=False)
    job_status_enum = postgresql.ENUM(
        "requested", "accepted", "in_progress", "completed", "cancelled", name="jobstatus", create_type=False
    )
    payment_status_enum = postgresql.ENUM(
        "initiated", "pending", "paid", "failed", "refunded", name="paymentstatus", create_type=False
    )
    payment_channel_enum = postgresql.ENUM(
        "mpesa", "tigopesa", "airtel", "mock", name="paymentchannel", create_type=False
    )

    for enum_type in (
        user_role_enum,
        kyc_status_enum,
        job_status_enum,
        payment_status_enum,
        payment_channel_enum,
    ):
        enum_type.create(bind, checkfirst=True)

    op.create_table(
        "users",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("role", user_role_enum, nullable=False, server_default="customer"),
        sa.Column("name", sa.String(length=255), nullable=False),
        sa.Column("phone", sa.String(length=32), nullable=False, unique=True),
        sa.Column("email", sa.String(length=255), nullable=False, unique=True),
        sa.Column("hashed_password", sa.String(length=255), nullable=False),
        sa.Column("avatar_url", sa.String(length=512), nullable=True),
        sa.Column("languages", postgresql.ARRAY(sa.String(length=10)), nullable=True),
        sa.Column("is_verified", sa.Boolean(), nullable=False, server_default=sa.text("false")),
        sa.Column("kyc_status", kyc_status_enum, nullable=False, server_default="pending"),
        sa.Column("created_at", sa.DateTime(), nullable=True),
    )
    op.create_index("ix_users_phone", "users", ["phone"], unique=False)
    op.create_index("ix_users_email", "users", ["email"], unique=False)

    op.create_table(
        "service_categories",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("slug", sa.String(length=64), nullable=False, unique=True),
        sa.Column("name_en", sa.String(length=255), nullable=False),
        sa.Column("name_sw", sa.String(length=255), nullable=False),
        sa.Column("icon", sa.String(length=255), nullable=True),
    )

    op.create_table(
        "provider_profiles",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("user_id", sa.Integer(), sa.ForeignKey("users.id"), nullable=False, unique=True),
        sa.Column("categories", postgresql.ARRAY(sa.String(length=64)), nullable=True),
        sa.Column("hourly_rate", sa.Integer(), nullable=True),
        sa.Column("service_area_geojson", sa.Text(), nullable=True),
        sa.Column("bio", sa.Text(), nullable=True),
        sa.Column("years_experience", sa.Integer(), nullable=True, server_default="0"),
        sa.Column("avg_rating", sa.Integer(), nullable=True, server_default="0"),
        sa.Column("jobs_completed", sa.Integer(), nullable=True, server_default="0"),
        sa.Column("is_featured", sa.Boolean(), nullable=False, server_default=sa.text("false")),
    )

    op.create_table(
        "addresses",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("user_id", sa.Integer(), sa.ForeignKey("users.id"), nullable=False),
        sa.Column("label", sa.String(length=255), nullable=True),
        sa.Column("line1", sa.String(length=255), nullable=True),
        sa.Column("ward", sa.String(length=255), nullable=True),
        sa.Column("district", sa.String(length=255), nullable=True),
        sa.Column("region", sa.String(length=255), nullable=True),
        sa.Column("lat", sa.String(length=64), nullable=True),
        sa.Column("lng", sa.String(length=64), nullable=True),
    )

    op.create_table(
        "jobs",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("customer_id", sa.Integer(), sa.ForeignKey("users.id"), nullable=False),
        sa.Column("provider_id", sa.Integer(), sa.ForeignKey("users.id"), nullable=False),
        sa.Column("category_id", sa.Integer(), sa.ForeignKey("service_categories.id"), nullable=False),
        sa.Column("title", sa.String(length=255), nullable=False),
        sa.Column("description", sa.Text(), nullable=True),
        sa.Column("photos", postgresql.JSONB(), nullable=True, server_default=sa.text("'[]'::jsonb")),
        sa.Column("location_lat", sa.String(length=64), nullable=True),
        sa.Column("location_lng", sa.String(length=64), nullable=True),
        sa.Column("scheduled_at", sa.DateTime(), nullable=True),
        sa.Column("status", job_status_enum, nullable=False, server_default="requested"),
        sa.Column("price_quote", sa.Integer(), nullable=True),
        sa.Column("currency", sa.String(length=8), nullable=False, server_default="TZS"),
        sa.Column("commission_rate", sa.Numeric(precision=5, scale=4), nullable=False, server_default="0.075"),
        sa.Column("created_at", sa.DateTime(), nullable=True),
        sa.Column("updated_at", sa.DateTime(), nullable=True),
    )

    op.create_table(
        "payments",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("job_id", sa.Integer(), sa.ForeignKey("jobs.id"), nullable=False),
        sa.Column("amount_gross", sa.Integer(), nullable=False),
        sa.Column("commission_amount", sa.Integer(), nullable=False),
        sa.Column("provider_payout", sa.Integer(), nullable=False),
        sa.Column("currency", sa.String(length=8), nullable=False, server_default="TZS"),
        sa.Column("status", payment_status_enum, nullable=False, server_default="initiated"),
        sa.Column("channel", payment_channel_enum, nullable=False, server_default="mock"),
        sa.Column("external_ref", sa.String(length=255), nullable=True),
        sa.Column("created_at", sa.DateTime(), nullable=True),
    )

    op.create_table(
        "chat_messages",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("job_id", sa.Integer(), sa.ForeignKey("jobs.id"), nullable=False),
        sa.Column("sender_user_id", sa.Integer(), sa.ForeignKey("users.id"), nullable=False),
        sa.Column("body", sa.Text(), nullable=False),
        sa.Column("media_url", sa.String(length=512), nullable=True),
        sa.Column("created_at", sa.DateTime(), nullable=True),
    )

    op.create_table(
        "reviews",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("job_id", sa.Integer(), sa.ForeignKey("jobs.id"), nullable=False),
        sa.Column("reviewer_user_id", sa.Integer(), sa.ForeignKey("users.id"), nullable=False),
        sa.Column("reviewee_user_id", sa.Integer(), sa.ForeignKey("users.id"), nullable=False),
        sa.Column("rating", sa.Integer(), nullable=False),
        sa.Column("comment", sa.Text(), nullable=True),
        sa.Column("created_at", sa.DateTime(), nullable=True),
    )

    op.create_table(
        "otps",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("phone", sa.String(length=32), nullable=False),
        sa.Column("code_hash", sa.String(length=255), nullable=False),
        sa.Column("expires_at", sa.DateTime(), nullable=False),
        sa.Column("attempts", sa.Integer(), nullable=False, server_default="0"),
    )
    op.create_index("ix_otps_phone", "otps", ["phone"], unique=False)

    op.create_table(
        "admin_audits",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("actor_user_id", sa.Integer(), sa.ForeignKey("users.id"), nullable=False),
        sa.Column("action", sa.String(length=255), nullable=False),
        sa.Column("entity", sa.String(length=255), nullable=False),
        sa.Column("entity_id", sa.String(length=255), nullable=False),
        sa.Column("meta", postgresql.JSONB(), nullable=True, server_default=sa.text("'{}'::jsonb")),
        sa.Column("created_at", sa.DateTime(), nullable=True),
    )


def downgrade() -> None:
    bind = op.get_bind()

    op.drop_table("admin_audits")
    op.drop_index("ix_otps_phone", table_name="otps")
    op.drop_table("otps")
    op.drop_table("reviews")
    op.drop_table("chat_messages")
    op.drop_table("payments")
    op.drop_table("jobs")
    op.drop_table("addresses")
    op.drop_table("provider_profiles")
    op.drop_table("service_categories")
    op.drop_index("ix_users_email", table_name="users")
    op.drop_index("ix_users_phone", table_name="users")
    op.drop_table("users")

    for enum_name in ("paymentchannel", "paymentstatus", "jobstatus", "kycstatus", "userrole"):
        postgresql.ENUM(name=enum_name).drop(bind, checkfirst=True)
