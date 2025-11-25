"""add service offerings and images tables

Revision ID: 0006
Revises: 0005
Create Date: 2025-11-25

"""
from alembic import op
import sqlalchemy as sa
from sqlalchemy.dialects import postgresql

# revision identifiers, used by Alembic.
revision = '0006'
down_revision = '0005_favorites_notifications'
branch_labels = None
depends_on = None


def upgrade():
    # service_categories table already exists from catalog.py
    # Just create service_offerings table
    op.create_table(
        'service_offerings',
        sa.Column('id', sa.Integer(), nullable=False),
        sa.Column('provider_profile_id', sa.Integer(), nullable=False),
        sa.Column('category_id', sa.Integer(), nullable=True),
        sa.Column('name', sa.String(length=255), nullable=False),
        sa.Column('description', sa.Text(), nullable=True),
        sa.Column('price_tsh', sa.Integer(), nullable=True),
        sa.Column('duration_minutes', sa.Integer(), nullable=True),
        sa.Column('available_from', sa.Time(), nullable=True),
        sa.Column('available_to', sa.Time(), nullable=True),
        sa.Column('display_order', sa.Integer(), nullable=True, server_default=sa.text('0')),
        sa.Column('is_active', sa.Boolean(), nullable=True, server_default=sa.text('true')),
        sa.Column('created_at', sa.DateTime(), server_default=sa.text('now()'), nullable=True),
        sa.Column('updated_at', sa.DateTime(), nullable=True),
        sa.ForeignKeyConstraint(['category_id'], ['service_categories.id'], ),
        sa.ForeignKeyConstraint(['provider_profile_id'], ['provider_profiles.id'], ondelete='CASCADE'),
        sa.PrimaryKeyConstraint('id')
    )

    # Create indexes for performance
    op.create_index('idx_offerings_provider', 'service_offerings', ['provider_profile_id'], unique=False)
    op.create_index('idx_offerings_category', 'service_offerings', ['category_id'], unique=False)
    op.create_index('idx_offerings_active', 'service_offerings', ['is_active'], unique=False)

    # Create service_offering_images table
    op.create_table(
        'service_offering_images',
        sa.Column('id', sa.Integer(), nullable=False),
        sa.Column('service_offering_id', sa.Integer(), nullable=False),
        sa.Column('image_url', sa.String(length=512), nullable=False),
        sa.Column('caption', sa.Text(), nullable=True),
        sa.Column('display_order', sa.Integer(), nullable=True, server_default=sa.text('0')),
        sa.Column('file_size_bytes', sa.Integer(), nullable=True),
        sa.Column('width_px', sa.Integer(), nullable=True),
        sa.Column('height_px', sa.Integer(), nullable=True),
        sa.Column('uploaded_at', sa.DateTime(), server_default=sa.text('now()'), nullable=True),
        sa.Column('is_primary', sa.Boolean(), nullable=True, server_default=sa.text('false')),
        sa.ForeignKeyConstraint(['service_offering_id'], ['service_offerings.id'], ondelete='CASCADE'),
        sa.PrimaryKeyConstraint('id')
    )

    # Create index for image queries
    op.create_index('idx_offering_images', 'service_offering_images',
                    ['service_offering_id', 'display_order'], unique=False)

    # Create unique partial index to ensure only one primary image per offering
    op.execute("""
        CREATE UNIQUE INDEX idx_one_primary_per_offering
        ON service_offering_images (service_offering_id)
        WHERE is_primary = true
    """)


def downgrade():
    op.drop_index('idx_one_primary_per_offering', table_name='service_offering_images')
    op.drop_index('idx_offering_images', table_name='service_offering_images')
    op.drop_table('service_offering_images')

    op.drop_index('idx_offerings_active', table_name='service_offerings')
    op.drop_index('idx_offerings_category', table_name='service_offerings')
    op.drop_index('idx_offerings_provider', table_name='service_offerings')
    op.drop_table('service_offerings')

    # Don't drop service_categories - it's used by catalog.py
