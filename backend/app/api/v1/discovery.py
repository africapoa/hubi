from datetime import time
import random
from fastapi import APIRouter, Depends, Query
from sqlalchemy.orm import Session
from passlib.context import CryptContext

from app import deps
from app.models.user import User, UserRole, ProviderProfile, AuthProvider
from app.models.service import ServiceOffering
from app.schemas.discovery import DiscoveryResponse, DiscoveryProvider
from app.services.discovery import get_discovery_data, get_provider_by_id

router = APIRouter(prefix="/discovery", tags=["discovery"])
pwd_context = CryptContext(schemes=["bcrypt"], deprecated="auto")


@router.get("", response_model=DiscoveryResponse)
@router.get("/", response_model=DiscoveryResponse, include_in_schema=False)
def fetch_discovery(
    db: Session = Depends(deps.get_db_session),
    lat: float | None = Query(default=None, description="User latitude"),
    lng: float | None = Query(default=None, description="User longitude"),
    category: str | None = Query(default=None, description="Filter by category"),
) -> DiscoveryResponse:
    """
    Get discovery data including areas and providers.

    Optionally provide user location to sort by distance.
    Optionally filter by category.
    """
    return get_discovery_data(
        db=db,
        user_lat=lat,
        user_lng=lng,
        category=category,
    )


@router.get("/provider/{provider_id}", response_model=DiscoveryProvider | None)
def fetch_provider(
    provider_id: str,
    db: Session = Depends(deps.get_db_session),
) -> DiscoveryProvider | None:
    """Get a single provider by public_id for deeplink/detail view"""
    return get_provider_by_id(db=db, provider_id=provider_id)


# Category metadata for generating realistic service offerings
_CATEGORY_METADATA = {
    'Chakula cha mama ntilie': {
        'services': [('Uji wa asubuhi', 600, 15), ('Pilau la mishkaki', 5000, 30), ('Chapati 2 + maharage', 1500, 20)],
        'available': ('05:30', '21:00'),
    },
    'Masaji na tiba asili': {
        'services': [('Masaji ya mgongo', 16000, 45), ('Mwili mzima saa 1', 32000, 60), ('Kupaka dawa ya viungo', 12000, 30)],
        'available': ('08:00', '20:00'),
    },
    'Udobi na pasi': {
        'services': [('Ndoo ya nguo ndogo', 3500, 90), ('Kupiga pasi seti', 4500, 60), ('Mashuka mawili', 4000, 45)],
        'available': ('07:00', '19:00'),
    },
    'Ufundi wa magari & pikipiki': {
        'services': [('Kubadilisha mafuta', 9000, 30), ('Breki ndogo', 6000, 45), ('Jump start msaada', 6000, 15)],
        'available': ('07:00', '20:00'),
    },
    'Ufundi wa simu': {
        'services': [('Kufunga tempered glass', 2500, 10), ('Kuflash simu', 6000, 25), ('Kubadilisha screen', 18000, 35)],
        'available': ('08:00', '20:00'),
    },
    'Ufundi wa umeme wa nyumbani': {
        'services': [('Kuunganisha chumba', 23000, 90), ('Soketi moja', 5500, 30), ('Kufunga bulb', 2500, 15)],
        'available': ('08:00', '18:00'),
    },
    'Uoshaji wa magari': {
        'services': [('Gari nje na ndani', 8000, 40), ('Pikipiki', 2500, 20), ('Coaster/Hiace', 12000, 60)],
        'available': ('06:00', '21:00'),
    },
    'Usafi wa nyumba': {
        'services': [('Nyumba nzima ndogo', 22000, 180), ('Vyoo viwili na bafu', 8000, 60), ('Kupiga dawa wadudu', 15000, 45)],
        'available': ('07:00', '19:30'),
    },
    'Usafiri wa bodaboda': {
        'services': [('Safari ya mtaa', 1200, 10), ('Kufikisha mzigo sokoni', 3000, 20)],
        'available': ('05:30', '22:00'),
    },
    'Useremala wa mbao': {
        'services': [('Meza ndogo', 65000, 2880), ('Fremu ya kitanda', 90000, 4320), ('Kiti cha mbao', 38000, 1440)],
        'available': ('08:00', '17:00'),
    },
    'Ushonaji wa nguo': {
        'services': [('Gauni la vitenge', 28000, 4320), ('Kufupisha nguo', 7000, 1440), ('Seti ya uniform', 25000, 2880)],
        'available': ('08:00', '19:00'),
    },
    'Ususi wa nywele': {
        'services': [('Matuta ya asili', 12000, 150), ('Mistari mafungu matatu', 8000, 90), ('Weaving full head', 18000, 180)],
        'available': ('08:00', '19:30'),
    },
}

_PROVIDERS = [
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
    {'name': 'Elegance Salon', 'category': 'Ususi wa nywele', 'area': 'Mbezi Beach B', 'lat': -6.730124, 'lng': 39.238654, 'phone': '+255765432109', 'rating': 47, 'since': 2016, 'home_visits': False, 'at_location': True, 'address': 'Mbezi Beach, Sam Nujoma Road, Plaza ya Mwangani'},
    {'name': 'Afya Clinic', 'category': 'Masaji na tiba asili', 'area': 'Kimara Mwisho', 'lat': -6.760234, 'lng': 39.185432, 'phone': '+255754876543', 'rating': 48, 'since': 2018, 'home_visits': False, 'at_location': True, 'address': 'Kimara Mwisho, Barabara ya Makongo'},
]


def _parse_time(time_str: str) -> time:
    h, m = map(int, time_str.split(':'))
    return time(h, m)


@router.post("/seed", tags=["admin"])
def seed_providers(db: Session = Depends(deps.get_db_session)) -> dict:
    """Seed database with sample provider data (DEV ONLY)"""
    created = 0
    skipped = 0

    for p in _PROVIDERS:
        existing = db.query(User).filter(User.phone == p['phone']).first()
        if existing:
            skipped += 1
            continue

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
        db.flush()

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
        db.flush()

        # Create service offerings
        if p['category'] in _CATEGORY_METADATA:
            meta = _CATEGORY_METADATA[p['category']]
            services = meta['services']
            avail_from, avail_to = meta['available']
            for i, (name, price, duration) in enumerate(random.sample(services, min(2, len(services)))):
                offering = ServiceOffering(
                    provider_profile_id=profile.id,
                    name=name,
                    price_tsh=price,
                    duration_minutes=duration,
                    available_from=_parse_time(avail_from),
                    available_to=_parse_time(avail_to),
                    display_order=i,
                    is_active=True,
                )
                db.add(offering)

        created += 1

    db.commit()
    return {"created": created, "skipped": skipped, "total_in_db": db.query(User).filter(User.role == UserRole.PROVIDER).count()}
