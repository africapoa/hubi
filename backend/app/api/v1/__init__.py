from fastapi import APIRouter

from app.api.v1 import (
    auth,
    categories,
    chat,
    discovery,
    favorites,
    jobs,
    locations,
    notifications,
    payments,
    provider_dashboard,
    providers,
    reviews,
    service_offerings,
    uploads,
    users,
    websocket,
)

router = APIRouter(prefix="/v1")
router.include_router(auth.router)
router.include_router(users.router)
router.include_router(providers.router)
router.include_router(categories.router)
router.include_router(jobs.router)
router.include_router(locations.router)
router.include_router(payments.router)
router.include_router(chat.router)
router.include_router(reviews.router)
router.include_router(uploads.router)
router.include_router(discovery.router)
router.include_router(favorites.router)
router.include_router(notifications.router)
router.include_router(provider_dashboard.router)
router.include_router(service_offerings.router, prefix="/service-offerings", tags=["service-offerings"])
router.include_router(websocket.router)
