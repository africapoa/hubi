from functools import lru_cache
from pathlib import Path

from pydantic_settings import BaseSettings, SettingsConfigDict

BASE_DIR = Path(__file__).resolve().parents[2]


class Settings(BaseSettings):
    app_env: str = "development"
    app_base_url: str = "https://hubi.africapoa.com"  # Base URL for building full URLs
    api_host: str = "0.0.0.0"
    api_port: int = 8000

    database_url: str = "postgresql+psycopg://hubi:hubi_dev@postgres:5432/hubi"
    redis_url: str = "redis://redis:6379/0"

    jwt_secret: str = "dev"
    jwt_refresh_secret: str = "dev-refresh"
    jwt_algorithm: str = "HS256"
    jwt_access_exp_minutes: int = 60 * 24 * 7  # 7 days
    jwt_refresh_exp_minutes: int = 60 * 24 * 365  # 1 year

    otp_sms_provider: str = "beem"  # "mock" or "beem"
    sms_sender_id: str = "HUBI"
    notification_provider: str = "fcm"  # "mock" or "fcm"
    whatsapp_template: str = (
        "Habari, ningependa huduma ya **{category}** kwa **{date}**, Job ID: {jobId}"
    )

    google_client_id: str | None = None
    google_client_secret: str | None = None

    sentry_dsn: str | None = None

    commission_rate_default: float = 0.075
    currency: str = "TZS"

    # Payment configuration
    # Platform fee tiers: [(max_amount, fee), ...] - last one is for amounts above all thresholds
    platform_fee_tier_1_max: int = 100_000  # Up to 100K
    platform_fee_tier_1_fee: int = 1_000
    platform_fee_tier_2_max: int = 200_000  # Up to 200K
    platform_fee_tier_2_fee: int = 2_000
    platform_fee_tier_3_fee: int = 4_000    # Above 200K

    # Disbursement rate: what percentage of job price provider receives
    # 1.0 = 100% (Option 4), 0.985 = 98.5% (Option 3)
    provider_disbursement_rate: float = 1.0

    # Selcom API credentials (for mobile money)
    selcom_vendor_id: str = ""
    selcom_api_key: str = ""
    selcom_api_secret: str = ""
    selcom_base_url: str = "https://apigw.selcommobile.com/v1"  # Production
    # selcom_base_url: str = "https://apigwtest.selcommobile.com/v1"  # Sandbox

    minio_endpoint: str = "http://minio:9000"
    minio_access_key: str = "minioadmin"
    minio_secret_key: str = "minioadmin123"
    minio_bucket: str = "hubi-assets"

    cors_origins: list[str] = [
        "http://localhost:8081",
        "http://127.0.0.1:8081",
        "http://localhost:19006",
        "http://127.0.0.1:19006",
    ]

    model_config = SettingsConfigDict(
        env_file="/app/.env",
        env_file_encoding="utf-8",
        extra="allow",
    )


@lru_cache(maxsize=1)
def get_settings() -> Settings:
    return Settings()


def to_full_url(relative_url: str | None) -> str | None:
    """Convert a relative URL to a full URL using the app base URL.

    If the URL is already absolute (starts with http), returns as-is.
    If null or empty, returns None.
    """
    if not relative_url:
        return None
    if relative_url.startswith("http://") or relative_url.startswith("https://"):
        return relative_url
    settings = get_settings()
    base_url = settings.app_base_url.rstrip("/")
    path = relative_url if relative_url.startswith("/") else f"/{relative_url}"
    return f"{base_url}{path}"
