import os

from celery import Celery
from celery.schedules import crontab

app = Celery("hubi")
app.conf.broker_url = os.getenv("REDIS_URL", "redis://redis:6379/0")
app.conf.result_backend = app.conf.broker_url

# Beat schedule for periodic tasks
app.conf.beat_schedule = {
    "check-undelivered-notifications": {
        "task": "app.tasks.notification_fallback.check_undelivered_notifications",
        "schedule": 180.0,  # Every 3 minutes
    },
}


@app.task
def health_task() -> str:
    return "ok"


# Import task modules at the end to register tasks (avoids circular imports)
from app.tasks import notification_fallback  # noqa: F401, E402
