"""
Discovery service - provides provider and area data for the discovery screen.
Now fetches real data from the database.
"""
from datetime import datetime
from typing import Any

from sqlalchemy.orm import Session, joinedload

from app.config import to_full_url
from app.models.user import ProviderProfile, User, UserRole
from app.models.service import ServiceOffering, ServiceOfferingImage
from app.schemas.discovery import (
    DiscoveryArea,
    DiscoveryProvider,
    DiscoveryResponse,
    ProviderSubService,
    ServiceImageSchema,
)


def _image_url(filename: str) -> str:
    return f"/static/discovery/{filename}"


# Static areas (these could also be moved to DB later)
_AREAS = [
    DiscoveryArea(
        id=1,
        name='Kimara Mwisho',
        subtitle='Huduma za haraka karibu na Kimara Mwisho',
        image_key='discover_area_market',
        image_url=_image_url('discover_area_market.jpg'),
    ),
    DiscoveryArea(
        id=2,
        name='Kimara Suka',
        subtitle='Waondoaji wa hitilafu za nyumbani Kimara',
        image_key='discover_area_city',
        image_url=_image_url('discover_area_city.jpg'),
    ),
    DiscoveryArea(
        id=3,
        name='Mbezi Mwisho',
        subtitle='Boda, fundi na karakana za Mbezi',
        image_key='discover_area_market',
        image_url=_image_url('discover_area_market.jpg'),
    ),
    DiscoveryArea(
        id=4,
        name='Mbezi Beach B',
        subtitle='Huduma za ufundi na saluni Mbezi Beach',
        image_key='discover_area_health',
        image_url=_image_url('discover_area_health.jpg'),
    ),
    DiscoveryArea(
        id=5,
        name='Goba Center',
        subtitle='Wasafishaji na mafundi wa Goba',
        image_key='discover_area_city',
        image_url=_image_url('discover_area_city.jpg'),
    ),
]


def _format_duration(minutes: int | None) -> str | None:
    """Format duration in minutes to human-readable string"""
    if minutes is None:
        return None
    if minutes < 60:
        return f"{minutes} min"
    hours = minutes // 60
    remaining_mins = minutes % 60
    if remaining_mins == 0:
        return f"{hours}h"
    return f"{hours}h {remaining_mins}m"


def _format_price(price_tsh: int | None) -> str:
    """Format price to TSh string"""
    if price_tsh is None:
        return "Bei inaulizika"
    return f"TSh {price_tsh:,}"


def _offering_to_subservice(offering: ServiceOffering) -> ProviderSubService:
    """Convert a ServiceOffering model to ProviderSubService schema"""
    images = [
        ServiceImageSchema(
            id=img.id,
            url=to_full_url(img.image_url),
            caption=img.caption,
            display_order=img.display_order,
            is_primary=img.is_primary,
        )
        for img in offering.images
    ]

    return ProviderSubService(
        id=offering.id,
        name=offering.name,
        price=_format_price(offering.price_tsh),
        duration=_format_duration(offering.duration_minutes),
        available_from=offering.available_from.strftime('%H:%M') if offering.available_from else None,
        available_to=offering.available_to.strftime('%H:%M') if offering.available_to else None,
        images=images,
    )


def _provider_to_discovery(
    user: User,
    profile: ProviderProfile,
    user_lat: float | None = None,
    user_lng: float | None = None,
) -> DiscoveryProvider:
    """Convert User/ProviderProfile to DiscoveryProvider schema"""

    # Calculate distance if user location provided
    distance_km = 0.0
    travel_time_minutes = 0
    if user_lat and user_lng and profile.business_location_lat and profile.business_location_lng:
        # Simple distance calculation (Haversine would be better)
        import math
        lat1, lon1 = math.radians(user_lat), math.radians(user_lng)
        lat2, lon2 = math.radians(profile.business_location_lat), math.radians(profile.business_location_lng)
        dlat = lat2 - lat1
        dlon = lon2 - lon1
        a = math.sin(dlat/2)**2 + math.cos(lat1) * math.cos(lat2) * math.sin(dlon/2)**2
        c = 2 * math.asin(math.sqrt(a))
        distance_km = round(6371 * c, 1)  # Earth radius in km
        # Estimate travel time (assume 20 km/h average in city)
        travel_time_minutes = int(distance_km * 3)

    # Get primary category
    category = profile.categories[0] if profile.categories else "Huduma"

    # Get year started
    since = str(user.created_at.year) if user.created_at else "2024"

    # Check if open now (simplified - check first offering's availability)
    is_open_now = True
    now = datetime.now().time()
    if profile.service_offerings:
        first_offering = profile.service_offerings[0]
        if first_offering.available_from and first_offering.available_to:
            is_open_now = first_offering.available_from <= now <= first_offering.available_to

    # Convert service offerings to sub_services
    sub_services = [
        _offering_to_subservice(offering)
        for offering in profile.service_offerings
        if offering.is_active
    ]

    # Get provider image (avatar) - convert to full URL
    image_url = to_full_url(user.avatar_url)
    # Cover photo can be on user or provider_profile table
    cover_photo = to_full_url(user.cover_photo_url) or to_full_url(profile.cover_photo_url)

    return DiscoveryProvider(
        id=user.public_id,
        name=user.name or profile.bio or "Mtoa Huduma",
        category=category,
        since=since,
        distance_km=distance_km,
        travel_time_minutes=travel_time_minutes,
        sub_services=sub_services,
        is_open_now=is_open_now,
        rating=profile.avg_rating / 10 if profile.avg_rating else 4.0,  # Convert from 0-50 to 0-5
        area_id=None,  # Could be determined from location
        area_name=None,
        image_key=None,
        image_url=image_url,
        cover_photo_url=cover_photo,
        latitude=profile.business_location_lat,
        longitude=profile.business_location_lng,
        phone_number=user.phone,
        accepts_home_visits=profile.accepts_home_visits,
        accepts_at_location=profile.accepts_at_location,
        business_address=profile.business_address,
        last_active_at=user.last_active_at,
    )


def get_discovery_data(
    db: Session,
    user_lat: float | None = None,
    user_lng: float | None = None,
    category: str | None = None,
) -> DiscoveryResponse:
    """
    Get discovery data from the database.

    Args:
        db: Database session
        user_lat: User's latitude for distance calculation
        user_lng: User's longitude for distance calculation
        category: Filter by category name
    """
    # Query providers with their profiles and service offerings
    query = (
        db.query(User)
        .join(ProviderProfile)
        .options(
            joinedload(User.provider_profile)
            .joinedload(ProviderProfile.service_offerings)
            .joinedload(ServiceOffering.images)
        )
        .filter(User.role == UserRole.PROVIDER)
    )

    # Filter by category if provided
    if category:
        query = query.filter(ProviderProfile.categories.contains([category]))

    providers_data = query.limit(100).all()

    # Convert to discovery schema
    providers = []
    for user in providers_data:
        if user.provider_profile:
            provider = _provider_to_discovery(
                user=user,
                profile=user.provider_profile,
                user_lat=user_lat,
                user_lng=user_lng,
            )
            providers.append(provider)

    # Sort by distance if location provided, otherwise by rating
    if user_lat and user_lng:
        providers.sort(key=lambda p: p.distance_km)
    else:
        providers.sort(key=lambda p: p.rating, reverse=True)

    return DiscoveryResponse(areas=_AREAS, providers=providers)


def get_provider_by_id(db: Session, provider_id: str) -> DiscoveryProvider | None:
    """Get a single provider by public_id for deeplink/detail view"""
    user = (
        db.query(User)
        .join(ProviderProfile)
        .options(
            joinedload(User.provider_profile)
            .joinedload(ProviderProfile.service_offerings)
            .joinedload(ServiceOffering.images)
        )
        .filter(User.public_id == provider_id)
        .filter(User.role == UserRole.PROVIDER)
        .first()
    )

    if not user or not user.provider_profile:
        return None

    return _provider_to_discovery(user=user, profile=user.provider_profile)
