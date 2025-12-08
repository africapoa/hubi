"""Payment API endpoints."""

from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel
from sqlalchemy.orm import Session

from app import deps
from app.models.job import Job, PaymentMethod, PaymentStatus, JobStatus
from app.models.user import User
from app.services.payments import calculate_platform_fee, get_fee_tiers, PaymentService

router = APIRouter(prefix="/payments", tags=["payments"])


# ============== Schemas ==============

class FeeTiersResponse(BaseModel):
    tiers: list[dict]
    currency: str = "TZS"


class CalculateFeeRequest(BaseModel):
    job_price: int


class CalculateFeeResponse(BaseModel):
    job_price: int
    platform_fee: int
    total: int
    currency: str = "TZS"


class PaymentSummaryResponse(BaseModel):
    job_id: str
    job_price: int
    platform_fee: int
    payment_method: str
    platform_fee_status: str
    provider_payment_status: str
    total_customer_pays: int
    provider_receives: int
    currency: str = "TZS"


class MarkFeePaidRequest(BaseModel):
    reference: str | None = None


class InitiatePaymentRequest(BaseModel):
    job_id: str
    phone_number: str
    channel: str = "mpesa"  # mpesa, tigopesa, airtel


class InitiatePaymentResponse(BaseModel):
    success: bool
    message: str
    reference: str | None = None


# ============== Endpoints ==============

@router.get("/fee-tiers", response_model=FeeTiersResponse)
def get_platform_fee_tiers():
    """Get the current platform fee tier structure.
    
    Used by Android app to display fee info before booking.
    """
    return FeeTiersResponse(tiers=get_fee_tiers())


@router.post("/calculate-fee", response_model=CalculateFeeResponse)
def calculate_fee(request: CalculateFeeRequest):
    """Calculate platform fee for a given job price.
    
    Used by Android app during booking flow.
    """
    fee = calculate_platform_fee(request.job_price)
    return CalculateFeeResponse(
        job_price=request.job_price,
        platform_fee=fee,
        total=request.job_price + fee
    )


@router.get("/{job_id}", response_model=PaymentSummaryResponse)
def get_payment_status(
    job_id: str,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Get payment status for a job.
    
    Returns payment summary including fee status and provider payment status.
    """
    # Find job by public_id
    job = db.query(Job).filter(Job.public_id == job_id).first()
    if not job:
        raise HTTPException(status_code=404, detail="Job not found")
    
    # Check user is customer or provider
    if job.customer_id != current_user.id and job.provider_id != current_user.id:
        raise HTTPException(status_code=403, detail="Not authorized")
    
    service = PaymentService(db)
    summary = service.get_payment_summary(job)
    return PaymentSummaryResponse(**summary)


@router.post("/{job_id}/mark-fee-paid", response_model=PaymentSummaryResponse)
def mark_platform_fee_paid(
    job_id: str,
    request: MarkFeePaidRequest,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Mark platform fee as paid for a job.
    
    Called after customer pays platform fee (typically via M-Pesa).
    For now this is manual - will be automated via Selcom webhook later.
    """
    job = db.query(Job).filter(Job.public_id == job_id).first()
    if not job:
        raise HTTPException(status_code=404, detail="Job not found")
    
    if job.customer_id != current_user.id:
        raise HTTPException(status_code=403, detail="Only customer can mark fee as paid")
    
    if job.platform_fee_status == PaymentStatus.PAID:
        raise HTTPException(status_code=400, detail="Fee already paid")
    
    service = PaymentService(db)
    service.mark_platform_fee_paid(job, request.reference)
    db.commit()
    db.refresh(job)
    
    summary = service.get_payment_summary(job)
    return PaymentSummaryResponse(**summary)


@router.post("/{job_id}/initiate", response_model=InitiatePaymentResponse)
def initiate_payment(
    job_id: str,
    request: InitiatePaymentRequest,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Initiate mobile money payment for platform fee.
    
    This will send a USSD push to the customer's phone.
    Currently returns mock response - will integrate Selcom later.
    """
    job = db.query(Job).filter(Job.public_id == job_id).first()
    if not job:
        raise HTTPException(status_code=404, detail="Job not found")
    
    if job.customer_id != current_user.id:
        raise HTTPException(status_code=403, detail="Only customer can initiate payment")
    
    if job.platform_fee_status == PaymentStatus.PAID:
        raise HTTPException(status_code=400, detail="Fee already paid")
    
    # TODO: Integrate Selcom API here
    # For now, return mock response
    return InitiatePaymentResponse(
        success=True,
        message=f"Payment request sent to {request.phone_number}. Please check your phone and enter PIN.",
        reference=f"MOCK-{job.public_id}"
    )


@router.post("/callback/selcom")
async def selcom_callback(
    db: Session = Depends(deps.get_db_session),
):
    """Webhook endpoint for Selcom payment notifications.
    
    Selcom will call this when payment is completed.
    TODO: Implement actual webhook handling with signature verification.
    """
    # TODO: Verify Selcom signature
    # TODO: Parse callback payload
    # TODO: Update job payment status
    # TODO: Send notification to user
    
    return {"status": "received"}
