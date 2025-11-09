import os

from celery import Celery

app = Celery("hubi")
app.conf.broker_url = os.getenv("REDIS_URL", "redis://redis:6379/0")
app.conf.result_backend = app.conf.broker_url


@app.task
def health_task() -> str:
    return "ok"
