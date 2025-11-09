from fastapi import APIRouter, Depends, HTTPException, Path
from sqlalchemy.orm import Session

from app import deps
from app.config import get_settings
from app.models.job import Job, Payment, PaymentChannel, PaymentStatus
from app.schemas.job import Payment as PaymentSchema
from app.schemas.job import PaymentCreate
from app.services.payments import get_payment_provider

router = APIRouter(prefix="/payments", tags=["payments"])
settings = get_settings()


@router.post("/initiate", response_model=PaymentSchema, status_code=201)
def initiate_payment(
    payload: PaymentCreate,
    db: Session = Depends(deps.get_db_session),
):
    job = db.query(Job).filter(Job.id == payload.job_id).first()
    if not job:
        raise HTTPException(status_code=404, detail="Job not found")

    commission_amount = int(payload.amount_gross * settings.commission_rate_default)
    provider_payout = payload.amount_gross - commission_amount

    payment = Payment(
        job_id=job.id,
        amount_gross=payload.amount_gross,
        commission_amount=commission_amount,
        provider_payout=provider_payout,
        currency=settings.currency,
        channel=payload.channel,
    )
    db.add(payment)
    db.commit()
    db.refresh(payment)

    provider = get_payment_provider()
    result = provider.charge(
        phone="255000000000",
        amount=payload.amount_gross,
        currency=settings.currency,
    )
    payment.external_ref = result.external_ref
    payment.status = PaymentStatus.PAID if result.status == "paid" else PaymentStatus.PENDING
    db.commit()
    db.refresh(payment)
    return payment


@router.post("/webhook/{provider}", response_model=dict)
def payment_webhook(provider: str = Path(...)):
    # Placeholder for real webhook validation
    return {"message": f"Webhook received from {provider}"}
