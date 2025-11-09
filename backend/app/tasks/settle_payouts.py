from loguru import logger

from app.tasks.celery_app import app


@app.task
def settle_payouts() -> None:
    logger.info("Running payout settlement task - to be implemented")
