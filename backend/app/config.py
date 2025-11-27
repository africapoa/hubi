from functools import lru_cache
from pathlib import Path

from pydantic_settings import BaseSettings, SettingsConfigDict

BASE_DIR = Path(__file__).resolve().parents[2]


class Settings(BaseSettings):
    app_env: str = "development"
    api_host: str = "0.0.0.0"
    api_port: int = 8000

    database_url: str = "postgresql+psycopg://hubi:hubi_dev@postgres:5432/hubi"
    redis_url: str = "redis://redis:6379/0"

    jwt_secret: str = "dev"
    jwt_refresh_secret: str = "dev-refresh"
    jwt_algorithm: str = "HS256"
    jwt_access_exp_minutes: int = 60 * 24 * 7  # 7 days
    jwt_refresh_exp_minutes: int = 60 * 24 * 365  # 1 year

    otp_sms_provider: str = "mock"  # "mock" or "beem"
    sms_sender_id: str = "HUBI"
    whatsapp_template: str = (
        "Habari, ningependa huduma ya **{category}** kwa **{date}**, Job ID: {jobId}"
    )

    google_client_id: str | None = None
    google_client_secret: str | None = None

    sentry_dsn: str | None = None

    commission_rate_default: float = 0.075
    currency: str = "TZS"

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
