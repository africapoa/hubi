from pydantic import BaseModel, ConfigDict


class ProviderSubService(BaseModel):
    name: str
    price: str
    duration: str | None = None
    available_from: str | None = None
    available_to: str | None = None


class DiscoveryArea(BaseModel):
    id: int
    name: str
    subtitle: str
    image_key: str | None = None
    image_url: str | None = None


class DiscoveryProvider(BaseModel):
    model_config = ConfigDict(extra='ignore')

    id: int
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
    latitude: float | None = None
    longitude: float | None = None
    phone_number: str | None = None
    # Service type fields (Phase 2)
    accepts_home_visits: bool = True
    accepts_at_location: bool = False
    business_address: str | None = None


class DiscoveryResponse(BaseModel):
    areas: list[DiscoveryArea]
    providers: list[DiscoveryProvider]
