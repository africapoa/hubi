"""
Seed script to populate the database with sample provider data.

Run this script from the backend directory:
    python scripts/seed_providers.py
"""
import os
import sys
from datetime import time
import random

# Add parent directory to path
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

from sqlalchemy.orm import Session
from app.db import SessionLocal
from app.models.user import User, UserRole, ProviderProfile, AuthProvider
from app.models.service import ServiceOffering
from passlib.context import CryptContext

pwd_context = CryptContext(schemes=["bcrypt"], deprecated="auto")


# Category metadata for generating realistic service offerings
CATEGORY_METADATA = {
    'Chakula cha mama ntilie': {
        'services': [
            ('Uji wa asubuhi', 600, 15),
            ('Pilau la mishkaki', 5000, 30),
            ('Chapati 2 + maharage', 1500, 20),
        ],
        'available': ('05:30', '21:00'),
    },
    'Masaji na tiba asili': {
        'services': [
            ('Masaji ya mgongo', 16000, 45),
            ('Mwili mzima saa 1', 32000, 60),
            ('Kupaka dawa ya viungo', 12000, 30),
            ('Steam ya mitishamba', 17000, 45),
        ],
        'available': ('08:00', '20:00'),
    },
    'Udobi na pasi': {
        'services': [
            ('Ndoo ya nguo ndogo', 3500, 90),
            ('Kupiga pasi seti', 4500, 60),
            ('Mashuka mawili', 4000, 45),
        ],
        'available': ('07:00', '19:00'),
    },
    'Ufundi wa magari & pikipiki': {
        'services': [
            ('Kubadilisha mafuta', 9000, 30),
            ('Breki ndogo', 6000, 45),
            ('Jump start msaada', 6000, 15),
            ('Kufunga tairi pikipiki', 4000, 20),
        ],
        'available': ('07:00', '20:00'),
    },
    'Ufundi wa simu': {
        'services': [
            ('Kufunga tempered glass', 2500, 10),
            ('Kuflash simu', 6000, 25),
            ('Kubadilisha screen', 18000, 35),
            ('Kurekebisha charging', 4000, 20),
        ],
        'available': ('08:00', '20:00'),
    },
    'Ufundi wa umeme wa nyumbani': {
        'services': [
            ('Kuunganisha chumba', 23000, 90),
            ('Soketi moja', 5500, 30),
            ('Kufunga bulb', 2500, 15),
            ('Ukaguzi wiring', 32000, 120),
        ],
        'available': ('08:00', '18:00'),
    },
    'Uoshaji wa magari': {
        'services': [
            ('Gari nje na ndani', 8000, 40),
            ('Pikipiki', 2500, 20),
            ('Coaster/Hiace', 12000, 60),
        ],
        'available': ('06:00', '21:00'),
    },
    'Usafi wa nyumba': {
        'services': [
            ('Nyumba nzima ndogo', 22000, 180),
            ('Vyoo viwili na bafu', 8000, 60),
            ('Kupiga dawa wadudu', 15000, 45),
        ],
        'available': ('07:00', '19:30'),
    },
    'Usafiri wa bodaboda': {
        'services': [
            ('Safari ya mtaa', 1200, 10),
            ('Kufikisha mzigo sokoni', 3000, 20),
        ],
        'available': ('05:30', '22:00'),
    },
    'Useremala wa mbao': {
        'services': [
            ('Meza ndogo', 65000, 2880),  # 2 days
            ('Fremu ya kitanda', 90000, 4320),  # 3 days
            ('Kiti cha mbao', 38000, 1440),  # 1 day
            ('Mlango ulioteleza', 12000, 180),
        ],
        'available': ('08:00', '17:00'),
    },
    'Ushonaji wa nguo': {
        'services': [
            ('Gauni la vitenge', 28000, 4320),  # 3 days
            ('Kufupisha nguo', 7000, 1440),  # 1 day
            ('Seti ya uniform', 25000, 2880),  # 2 days
            ('Suruali ya kitenge', 18000, 1440),
        ],
        'available': ('08:00', '19:00'),
    },
    'Ususi wa nywele': {
        'services': [
            ('Matuta ya asili', 12000, 150),
            ('Mistari mafungu matatu', 8000, 90),
            ('Weaving full head', 18000, 180),
            ('Kuchana na treatment', 10000, 60),
        ],
        'available': ('08:00', '19:30'),
    },
}

# Sample provider data (simplified from the mock data)
PROVIDERS = [
    {'name': 'Rose Connect', 'category': 'Ususi wa nywele', 'area': 'Mbezi Mwisho', 'lat': -6.783828, 'lng': 39.226763, 'phone': '+255753716127', 'rating': 46, 'since': 2011},
    {'name': 'Noela Focus', 'category': 'Ufundi wa umeme wa nyumbani', 'area': 'Mbezi Mwisho', 'lat': -6.77866, 'lng': 39.242755, 'phone': '+255719881444', 'rating': 47, 'since': 2014},
    {'name': 'Mussa Studio', 'category': 'Ufundi wa simu', 'area': 'Kimara Mwisho', 'lat': -6.757865, 'lng': 39.179891, 'phone': '+255755296821', 'rating': 43, 'since': 2017},
    {'name': 'Omary Corner', 'category': 'Uoshaji wa magari', 'area': 'Kimara Mwisho', 'lat': -6.759981, 'lng': 39.181904, 'phone': '+255759799763', 'rating': 42, 'since': 2009},
    {'name': 'Esther Craft', 'category': 'Uoshaji wa magari', 'area': 'Kimara Mwisho', 'lat': -6.766633, 'lng': 39.194431, 'phone': '+255764423510', 'rating': 49, 'since': 2011},
    {'name': 'Mwajuma Focus', 'category': 'Usafi wa nyumba', 'area': 'Kimara Mwisho', 'lat': -6.773643, 'lng': 39.183919, 'phone': '+255767697508', 'rating': 48, 'since': 2011},
    {'name': 'Godwin Express', 'category': 'Chakula cha mama ntilie', 'area': 'Kimara Suka', 'lat': -6.753868, 'lng': 39.153525, 'phone': '+255753357666', 'rating': 45, 'since': 2020},
    {'name': 'Agnes Group', 'category': 'Ususi wa nywele', 'area': 'Mbezi Beach B', 'lat': -6.736956, 'lng': 39.228796, 'phone': '+255753208991', 'rating': 46, 'since': 2018},
    {'name': 'Godwin Solutions', 'category': 'Uoshaji wa magari', 'area': 'Mbezi Mwisho', 'lat': -6.775956, 'lng': 39.240375, 'phone': '+255768471999', 'rating': 48, 'since': 2010},
    {'name': 'Lilian Fundi', 'category': 'Udobi na pasi', 'area': 'Goba Center', 'lat': -6.759528, 'lng': 39.255785, 'phone': '+255769662269', 'rating': 46, 'since': 2022},
    {'name': 'Baraka Point', 'category': 'Masaji na tiba asili', 'area': 'Kimara Mwisho', 'lat': -6.764403, 'lng': 39.188514, 'phone': '+255742165446', 'rating': 41, 'since': 2020},
    {'name': 'Omary Fixers', 'category': 'Useremala wa mbao', 'area': 'Kimara Mwisho', 'lat': -6.759369, 'lng': 39.179701, 'phone': '+255719652235', 'rating': 40, 'since': 2008},
    {'name': 'Mwajuma Express', 'category': 'Masaji na tiba asili', 'area': 'Mbezi Mwisho', 'lat': -6.789497, 'lng': 39.235866, 'phone': '+255714512845', 'rating': 38, 'since': 2020},
    {'name': 'Lilian Point', 'category': 'Ushonaji wa nguo', 'area': 'Kimara Suka', 'lat': -6.741842, 'lng': 39.162635, 'phone': '+255715871969', 'rating': 40, 'since': 2016},
    {'name': 'Happy Express', 'category': 'Ufundi wa simu', 'area': 'Kimara Mwisho', 'lat': -6.773635, 'lng': 39.196818, 'phone': '+255759848902', 'rating': 42, 'since': 2021},
    {'name': 'Happy Team', 'category': 'Ufundi wa umeme wa nyumbani', 'area': 'Mbezi Mwisho', 'lat': -6.790473, 'lng': 39.227203, 'phone': '+255714620182', 'rating': 46, 'since': 2012},
    {'name': 'Hidaya Services', 'category': 'Ushonaji wa nguo', 'area': 'Mbezi Beach B', 'lat': -6.729732, 'lng': 39.239865, 'phone': '+255768367309', 'rating': 48, 'since': 2021},
    {'name': 'Lilian Connect', 'category': 'Usafiri wa bodaboda', 'area': 'Mbezi Mwisho', 'lat': -6.796259, 'lng': 39.236999, 'phone': '+255753371235', 'rating': 41, 'since': 2010},
    {'name': 'Lilian Studio', 'category': 'Ushonaji wa nguo', 'area': 'Goba Center', 'lat': -6.76363, 'lng': 39.255695, 'phone': '+255769999237', 'rating': 41, 'since': 2010},
    {'name': 'Rose Craft', 'category': 'Ushonaji wa nguo', 'area': 'Kimara Mwisho', 'lat': -6.75953, 'lng': 39.19013, 'phone': '+255757533949', 'rating': 41, 'since': 2012},
    # Fixed-location providers
    {'name': 'Elegance Salon', 'category': 'Ususi wa nywele', 'area': 'Mbezi Beach B', 'lat': -6.730124, 'lng': 39.238654, 'phone': '+255765432109', 'rating': 47, 'since': 2016, 'home_visits': False, 'at_location': True, 'address': 'Mbezi Beach, Sam Nujoma Road, Plaza ya Mwangani, Ghorofa ya 2'},
    {'name': 'Afya Clinic', 'category': 'Masaji na tiba asili', 'area': 'Kimara Mwisho', 'lat': -6.760234, 'lng': 39.185432, 'phone': '+255754876543', 'rating': 48, 'since': 2018, 'home_visits': False, 'at_location': True, 'address': 'Kimara Mwisho, Barabara ya Makongo, Jengo la Faraja, Chumba 105'},
    {'name': 'Mobile Barber Shop', 'category': 'Ususi wa nywele', 'area': 'Kimara Suka', 'lat': -6.752187, 'lng': 39.164532, 'phone': '+255756789012', 'rating': 45, 'since': 2020, 'home_visits': True, 'at_location': True, 'address': 'Kimara Suka, karibu na Soko Kuu, Jengo la Mwenge'},
]


def parse_time(time_str: str) -> time:
    """Parse HH:MM string to time object"""
    h, m = map(int, time_str.split(':'))
    return time(h, m)


def create_service_offerings(db: Session, provider_profile: ProviderProfile, category: str) -> list[ServiceOffering]:
    """Create service offerings for a provider based on their category"""
    offerings = []

    if category not in CATEGORY_METADATA:
        return offerings

    metadata = CATEGORY_METADATA[category]
    services = metadata['services']
    available_from, available_to = metadata['available']

    # Pick 2-3 random services from the category
    num_services = min(len(services), random.randint(2, 3))
    selected_services = random.sample(services, num_services)

    for i, (name, price, duration) in enumerate(selected_services):
        offering = ServiceOffering(
            provider_profile_id=provider_profile.id,
            name=name,
            price_tsh=price,
            duration_minutes=duration,
            available_from=parse_time(available_from),
            available_to=parse_time(available_to),
            display_order=i,
            is_active=True,
        )
        db.add(offering)
        offerings.append(offering)

    return offerings


def seed_providers(db: Session):
    """Seed the database with provider data"""
    print("Seeding provider data...")

    created_count = 0
    skipped_count = 0

    for p in PROVIDERS:
        # Check if user with this phone already exists
        existing = db.query(User).filter(User.phone == p['phone']).first()
        if existing:
            print(f"  Skipping {p['name']} - phone {p['phone']} already exists")
            skipped_count += 1
            continue

        # Create user
        user = User(
            name=p['name'],
            phone=p['phone'],
            email=f"{p['name'].lower().replace(' ', '.')}@hubi.example.com",
            hashed_password=pwd_context.hash("provider123"),
            role=UserRole.PROVIDER,
            is_verified=True,
            auth_provider=AuthProvider.OTP,
        )
        db.add(user)
        db.flush()  # Get user ID

        # Create provider profile
        profile = ProviderProfile(
            user_id=user.id,
            categories=[p['category']],
            bio=f"Mtaalamu wa {p['category']} tangu {p['since']}",
            years_experience=2024 - p['since'],
            avg_rating=p['rating'],
            business_address=p.get('address'),
            business_location_lat=p['lat'],
            business_location_lng=p['lng'],
            accepts_home_visits=p.get('home_visits', True),
            accepts_at_location=p.get('at_location', False),
        )
        db.add(profile)
        db.flush()  # Get profile ID

        # Create service offerings
        offerings = create_service_offerings(db, profile, p['category'])

        print(f"  Created {p['name']} with {len(offerings)} services")
        created_count += 1

    db.commit()
    print(f"\nDone! Created {created_count} providers, skipped {skipped_count}")


def main():
    db = SessionLocal()
    try:
        seed_providers(db)
    finally:
        db.close()


if __name__ == "__main__":
    main()
