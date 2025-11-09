from fastapi import APIRouter

from app.schemas.discovery import DiscoveryResponse
from app.services.discovery import get_discovery_data

router = APIRouter(prefix="/discovery", tags=["discovery"])


@router.get("", response_model=DiscoveryResponse)
@router.get("/", response_model=DiscoveryResponse, include_in_schema=False)
def fetch_discovery() -> DiscoveryResponse:
    return get_discovery_data()
