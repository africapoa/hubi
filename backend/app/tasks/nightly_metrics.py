from loguru import logger

from app.tasks.celery_app import app


@app.task
def nightly_metrics() -> None:
    logger.info("Running nightly metrics task - to be implemented")
