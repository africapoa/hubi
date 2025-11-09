from app.tasks.celery_app import app


@app.task
def send_otp_task(phone: str, message: str) -> None:
    from app.services.sms import get_sms_provider

    provider = get_sms_provider()
    provider.send(phone, message)
