"""Update the most recently created user to be a provider with test data"""
from datetime import datetime, timedelta
from app.db import SessionLocal
from app.models.user import User, UserRole
from app.models.job import Job, JobStatus, Review
from app.models.catalog import ServiceCategory

def update_and_seed():
    db = SessionLocal()

    try:
        # Get the provider we created earlier
        existing_provider = db.query(User).filter(User.id == 10).first()

        if not existing_provider:
            print("No provider found with ID 10")
            return

        print(f"Current provider: {existing_provider.name}")
        print(f"  Email: {existing_provider.email}")
        print(f"  Phone: {existing_provider.phone}")
        print(f"  Role: {existing_provider.role}")

        # Count jobs assigned to this provider
        job_count = db.query(Job).filter(Job.provider_id == existing_provider.id).count()
        print(f"  Jobs assigned: {job_count}")

        # Now check if there's any user with nitu in their data
        all_users = db.query(User).all()
        print("\nAll users:")
        for u in all_users:
            print(f"  {u.id}: {u.name} - {u.email or 'no email'} - {u.phone or 'no phone'} - {u.role}")

    except Exception as e:
        print(f"Error: {e}")
        db.rollback()
    finally:
        db.close()

if __name__ == "__main__":
    update_and_seed()
