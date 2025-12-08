from contextlib import asynccontextmanager
from datetime import datetime, timezone
from pathlib import Path

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from fastapi.staticfiles import StaticFiles

from app.api.v1 import router as api_router
from app.api.v1 import links
from app.config import get_settings
from app.services.websocket import get_connection_manager

settings = get_settings()


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Manage application lifecycle - startup and shutdown."""
    # Startup
    manager = get_connection_manager()
    await manager.start_pubsub_listener()
    yield
    # Shutdown
    await manager.stop_pubsub_listener()


app = FastAPI(title="Hubi API", version="1.0.0", redirect_slashes=False, lifespan=lifespan)

static_dir = Path(__file__).resolve().parent / "static"
if static_dir.exists():
    app.mount("/static", StaticFiles(directory=static_dir), name="static")
app.add_middleware(
    CORSMiddleware,
    allow_origins=settings.cors_origins or ["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)
app.include_router(api_router)
app.include_router(links.router)  # Short links at root level (/j/xxx, /p/xxx)


@app.get("/healthz", tags=["health"])
def healthz():
    return {"status": "ok", "timestamp": datetime.now(timezone.utc).isoformat()}
