"""Add payment tracking fields to jobs

Revision ID: 0012
Revises: 0011
Create Date: 2025-12-08
"""

from alembic import op
import sqlalchemy as sa


revision = "0012"
down_revision = "0011"
branch_labels = None
depends_on = None


def upgrade() -> None:
    # Create payment method enum
    op.execute("CREATE TYPE paymentmethod AS ENUM ('cash', 'mobile_money')")

    # Add payment fields to jobs table
    op.add_column("jobs", sa.Column("payment_method", sa.Enum('cash', 'mobile_money', name='paymentmethod'), nullable=True))
    op.add_column("jobs", sa.Column("platform_fee", sa.Integer(), nullable=True, server_default='0'))
    op.add_column("jobs", sa.Column("platform_fee_status", sa.String(20), nullable=True, server_default='pending'))
    op.add_column("jobs", sa.Column("provider_payment_status", sa.String(20), nullable=True, server_default='pending'))
    op.add_column("jobs", sa.Column("selcom_reference", sa.String(255), nullable=True))

    # Set default payment method for existing jobs
    op.execute("UPDATE jobs SET payment_method = 'cash' WHERE payment_method IS NULL")
    op.execute("UPDATE jobs SET platform_fee = 0 WHERE platform_fee IS NULL")
    op.execute("UPDATE jobs SET platform_fee_status = 'pending' WHERE platform_fee_status IS NULL")
    op.execute("UPDATE jobs SET provider_payment_status = 'pending' WHERE provider_payment_status IS NULL")


def downgrade() -> None:
    op.drop_column("jobs", "selcom_reference")
    op.drop_column("jobs", "provider_payment_status")
    op.drop_column("jobs", "platform_fee_status")
    op.drop_column("jobs", "platform_fee")
    op.drop_column("jobs", "payment_method")
    op.execute("DROP TYPE paymentmethod")
