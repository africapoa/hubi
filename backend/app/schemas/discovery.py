from datetime import datetime
from pydantic import BaseModel, ConfigDict


class ServiceImageSchema(BaseModel):
    """Image associated with a service offering"""
    id: int
    url: str
    caption: str | None = None
    display_order: int = 0
    is_primary: bool = False


class ProviderSubService(BaseModel):
    """Service offering for a provider"""
    id: int | None = None  # Service offering ID (null for legacy)
    name: str
    price: str
    duration: str | None = None
    available_from: str | None = None
    available_to: str | None = None
    images: list[ServiceImageSchema] = []


class DiscoveryArea(BaseModel):
    id: int
    name: str
    subtitle: str
    image_key: str | None = None
    image_url: str | None = None


class DiscoveryProvider(BaseModel):
    model_config = ConfigDict(extra='ignore')

    id: str  # public_id for URL-safe references
    name: str
    category: str
    since: str
    distance_km: float
    travel_time_minutes: int
    sub_services: list[ProviderSubService] = []
    is_open_now: bool
    rating: float
    area_id: int | None = None
    area_name: str | None = None
    image_key: str | None = None
    image_url: str | None = None
    cover_photo_url: str | None = None
    latitude: float | None = None
    longitude: float | None = None
    phone_number: str | None = None
    # Service type fields (Phase 2)
    accepts_home_visits: bool = True
    accepts_at_location: bool = False
    business_address: str | None = None
    # Online status
    last_active_at: datetime | None = None


class DiscoveryResponse(BaseModel):
    areas: list[DiscoveryArea]
    providers: list[DiscoveryProvider]
