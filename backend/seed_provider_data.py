"""Seed script to create fake provider dashboard data"""
from datetime import datetime, timedelta
from app.db import SessionLocal
from app.models.user import User, UserRole
from app.models.job import Job, JobStatus, Review

def seed_provider_dashboard_data():
    """Create fake data for testing provider dashboard"""
    db = SessionLocal()

    try:
        # Find any existing provider
        provider = db.query(User).filter(User.role == UserRole.PROVIDER).first()

        if not provider:
            print("No provider found in database")
            return

        print(f"Found provider: {provider.name} (ID: {provider.id})")

        # Update provider to have email nitu@ap.com so app can access
        provider.email = "nitu@ap.com"
        provider.name = "Mjanja"
        db.commit()
        print("Updated provider email to nitu@ap.com")

        # Find a customer to create jobs with
        customer = db.query(User).filter(User.role == UserRole.CUSTOMER).first()
        if not customer:
            print("No customer found")
            return

        print(f"Found customer: {customer.name} (ID: {customer.id})")

        # Create some completed jobs (for earnings)
        today = datetime.now()

        # Find or create a category for jobs (need category_id)
        from app.models.catalog import ServiceCategory
        category = db.query(ServiceCategory).first()
        if not category:
            # Create a default category
            category = ServiceCategory(
                slug="usafi",
                name_en="Cleaning",
                name_sw="Usafi"
            )
            db.add(category)
            db.commit()
            db.refresh(category)
            print(f"Created default category: {category.name_en} (ID: {category.id})")

        # Today's completed job (for today's earnings)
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

        # Another completed job from this month
        week_ago = today - timedelta(days=7)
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

        # Active job (accepted)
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

        # Pending booking requests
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

        # Add some reviews (using job_id from committed jobs)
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
        print("✅ Successfully created fake provider dashboard data!")
        print(f"   - 2 completed jobs (earnings)")
        print(f"   - 1 active job")
        print(f"   - 2 pending booking requests")
        print(f"   - 2 reviews (rating: 4.5)")

    except Exception as e:
        print(f"Error: {e}")
        db.rollback()
    finally:
        db.close()

if __name__ == "__main__":
    seed_provider_dashboard_data()
