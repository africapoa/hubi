from pydantic import BaseModel


class DiscoveryArea(BaseModel):
    id: int
    name: str
    subtitle: str
    image_key: str | None = None
    image_url: str | None = None


class DiscoveryProvider(BaseModel):
    id: int
    name: str
    category: str
    since: str
    distance_km: float
    travel_time_minutes: int
    price_label: str
    is_open_now: bool
    rating: float
    area_id: int | None = None
    area_name: str | None = None
    image_key: str | None = None
    image_url: str | None = None
    latitude: float | None = None
    longitude: float | None = None


class DiscoveryResponse(BaseModel):
    areas: list[DiscoveryArea]
    providers: list[DiscoveryProvider]
