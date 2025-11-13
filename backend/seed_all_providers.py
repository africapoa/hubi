"""Create test data for all provider users"""
from datetime import datetime, timedelta
from app.db import SessionLocal
from app.models.user import User, UserRole
from app.models.job import Job, JobStatus, Review
from app.models.catalog import ServiceCategory

def seed_all_providers():
    db = SessionLocal()

    try:
        # Get or create a category
        category = db.query(ServiceCategory).first()
        if not category:
            category = ServiceCategory(
                slug="usafi",
                name_en="Cleaning",
                name_sw="Usafi"
            )
            db.add(category)
            db.commit()
            db.refresh(category)

        # Get all providers
        providers = db.query(User).filter(User.role == UserRole.PROVIDER).all()

        # Get a customer for jobs
        customer = db.query(User).filter(User.role == UserRole.CUSTOMER).first()
        if not customer:
            # If no customers, use first provider as customer for test data
            customer = providers[0] if providers else None

        if not customer:
            print("No users found to create jobs")
            return

        today = datetime.now()
        week_ago = today - timedelta(days=7)

        for provider in providers:
            print(f"Creating data for provider {provider.id}: {provider.email or provider.phone}")

            # Clear existing data for this provider (reviews first due to foreign key)
            db.query(Review).filter(Review.reviewee_user_id == provider.id).delete()
            db.query(Job).filter(Job.provider_id == provider.id).delete()
            db.commit()

            # Create 2 completed jobs (for earnings)
            job1 = Job(
                title="Usafi wa nyumba",
                description="Kusafisha nyumba ya vyumba 3",
                customer_id=customer.id,
                provider_id=provider.id,
                category_id=category.id,
                status=JobStatus.COMPLETED,
                price_quote=35000,
                scheduled_at=today,
                created_at=today,
                updated_at=today
            )
            db.add(job1)

            job2 = Job(
                title="Kupika chakula",
                description="Kupika chakula cha sherehe",
                customer_id=customer.id,
                provider_id=provider.id,
                category_id=category.id,
                status=JobStatus.COMPLETED,
                price_quote=50000,
                scheduled_at=week_ago,
                created_at=week_ago,
                updated_at=week_ago
            )
            db.add(job2)

            # Create 1 active job
            job3 = Job(
                title="Ujenzi wa ukuta",
                description="Kujenga ukuta wa nyuma",
                customer_id=customer.id,
                provider_id=provider.id,
                category_id=category.id,
                status=JobStatus.ACCEPTED,
                price_quote=120000,
                scheduled_at=today + timedelta(days=2),
                created_at=today
            )
            db.add(job3)

            # Create 2 pending booking requests
            tomorrow = today + timedelta(days=1)
            job4 = Job(
                title="Usafi wa ofisi",
                description="Kusafisha ofisi kubwa",
                customer_id=customer.id,
                provider_id=provider.id,
                category_id=category.id,
                status=JobStatus.REQUESTED,
                price_quote=45000,
                scheduled_at=tomorrow,
                location_lat="-6.7924",
                location_lng="39.2083",
                created_at=today
            )
            db.add(job4)

            job5 = Job(
                title="Marekebisho ya umeme",
                description="Rekebisha waya za umeme",
                customer_id=customer.id,
                provider_id=provider.id,
                category_id=category.id,
                status=JobStatus.REQUESTED,
                price_quote=75000,
                scheduled_at=tomorrow + timedelta(hours=6),
                location_lat="-6.8000",
                location_lng="39.2500",
                created_at=today
            )
            db.add(job5)

            db.commit()
            db.refresh(job1)
            db.refresh(job2)

            # Create 2 reviews
            review1 = Review(
                job_id=job1.id,
                reviewer_user_id=customer.id,
                reviewee_user_id=provider.id,
                rating=5,
                comment="Kazi nzuri sana! Nilifurahia huduma zake.",
                created_at=week_ago
            )
            db.add(review1)

            review2 = Review(
                job_id=job2.id,
                reviewer_user_id=customer.id,
                reviewee_user_id=provider.id,
                rating=4,
                comment="Vizuri, lakini alifika kuchelewa kidogo.",
                created_at=today - timedelta(days=14)
            )
            db.add(review2)

            db.commit()
            print(f"  ✅ Created 5 jobs and 2 reviews for provider {provider.id}")

        print(f"\n✅ Successfully created test data for {len(providers)} providers!")

    except Exception as e:
        print(f"Error: {e}")
        import traceback
        traceback.print_exc()
        db.rollback()
    finally:
        db.close()

if __name__ == "__main__":
    seed_all_providers()
