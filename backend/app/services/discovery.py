from app.schemas.discovery import DiscoveryArea, DiscoveryProvider, DiscoveryResponse


def _image_url(filename: str) -> str:
    return f"/static/discovery/{filename}"

_AREAS = [
    DiscoveryArea(
        id=1,
        name="Bonde la Mpiji",
        subtitle="3 services nearby",
        image_key="discover_area_market",
        image_url=_image_url("discover_area_market.jpg"),
    ),
    DiscoveryArea(
        id=2,
        name="Mabibo",
        subtitle="5 services nearby",
        image_key="discover_area_health",
        image_url=_image_url("discover_area_health.jpg"),
    ),
    DiscoveryArea(
        id=3,
        name="Kinondoni",
        subtitle="2 services nearby",
        image_key="discover_area_city",
        image_url=_image_url("discover_area_city.jpg"),
    ),
    DiscoveryArea(
        id=4,
        name="Mbagala",
        subtitle="4 services nearby",
        image_key="discover_area_market",
        image_url=_image_url("discover_area_market.jpg"),
    ),
]

_PROVIDERS = [
    DiscoveryProvider(
        id=1,
        name="Bonder Shop",
        category="General services",
        since="1998",
        distance_km=0.8,
        travel_time_minutes=10,
        price_label="from TSh 5,000",
        is_open_now=True,
        rating=4.7,
        area_id=1,
        area_name="Bonde la Mpiji",
        image_key="discover_area_market",
        image_url=_image_url("discover_area_market.jpg"),
        latitude=-6.7783,
        longitude=39.2083,
    ),
    DiscoveryProvider(
        id=2,
        name="Mzibuzi Mjapisi",
        category="Health clinic",
        since="2005",
        distance_km=1.5,
        travel_time_minutes=15,
        price_label="Free",
        is_open_now=True,
        rating=4.9,
        area_id=2,
        area_name="Mabibo",
        image_key="discover_area_health",
        image_url=_image_url("discover_area_health.jpg"),
        latitude=-6.7921,
        longitude=39.2262,
    ),
    DiscoveryProvider(
        id=3,
        name="Magembe Mletsheni",
        category="Community support",
        since="2012",
        distance_km=2.3,
        travel_time_minutes=22,
        price_label="from TSh 2,000",
        is_open_now=False,
        rating=4.3,
        area_id=3,
        area_name="Kinondoni",
        image_key="discover_area_city",
        image_url=_image_url("discover_area_city.jpg"),
        latitude=-6.7324,
        longitude=39.2405,
    ),
]


def get_discovery_data() -> DiscoveryResponse:
    return DiscoveryResponse(areas=_AREAS, providers=_PROVIDERS)
