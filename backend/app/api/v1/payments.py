from fastapi import APIRouter, Depends, HTTPException, Path
from pydantic import BaseModel
from sqlalchemy.orm import Session

from app import deps
from app.config import get_settings
from app.models.job import Job, Payment, PaymentChannel, PaymentStatus
from app.models.user import User
from app.schemas.job import Payment as PaymentSchema
from app.schemas.job import PaymentCreate
from app.services.payments import get_payment_provider

router = APIRouter(prefix="/payments", tags=["payments"])
settings = get_settings()


class PaymentHistory(BaseModel):
    id: int
    provider_name: str
    service_name: str
    amount: int
    date: str
    payment_method: str
    status: str
    transaction_id: str


@router.get("/history", response_model=list[PaymentHistory])
def get_payment_history(
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Get user's payment history"""
    payments = db.execute(
        """
        SELECT
            p.id,
            u.name as provider_name,
            j.title as service_name,
            p.amount_gross as amount,
            to_char(p.created_at, 'YYYY-MM-DD') as date,
            p.channel as payment_method,
            p.status,
            COALESCE(p.external_ref, 'TXN' || LPAD(p.id::text, 6, '0')) as transaction_id
        FROM payments p
        JOIN jobs j ON p.job_id = j.id
        JOIN users u ON j.provider_id = u.id
        WHERE j.customer_id = :user_id
        ORDER BY p.created_at DESC
        """,
        {"user_id": current_user.id}
    ).mappings().all()

    return [
        PaymentHistory(
            id=p["id"],
            provider_name=p["provider_name"],
            service_name=p["service_name"],
            amount=p["amount"],
            date=p["date"],
            payment_method=p["payment_method"],
            status=p["status"],
            transaction_id=p["transaction_id"],
        )
        for p in payments
    ]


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
