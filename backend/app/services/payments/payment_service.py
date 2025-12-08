"""Payment service for handling platform fees and escrow payments."""

import logging
from sqlalchemy.orm import Session

from app.models.job import Job, PaymentMethod, PaymentStatus
from app.config import get_settings
from .fee_calculator import calculate_platform_fee, calculate_provider_payout

logger = logging.getLogger(__name__)


class PaymentService:
    """Handles payment operations for jobs."""
    
    def __init__(self, db: Session):
        self.db = db
        self.settings = get_settings()
    
    def set_job_payment_details(
        self,
        job: Job,
        payment_method: PaymentMethod,
        job_price: int
    ) -> Job:
        """Set payment method and calculate platform fee for a job.
        
        Called when booking is created.
        """
        job.payment_method = payment_method
        job.price_quote = job_price
        job.platform_fee = calculate_platform_fee(job_price)
        job.platform_fee_status = PaymentStatus.PENDING
        job.provider_payment_status = PaymentStatus.PENDING
        
        logger.info(
            f"Job {job.id}: payment_method={payment_method.value}, "
            f"price={job_price}, platform_fee={job.platform_fee}"
        )
        
        return job
    
    def mark_platform_fee_paid(self, job: Job, reference: str = None) -> Job:
        """Mark platform fee as paid.
        
        Called after customer pays the platform fee (via M-Pesa).
        """
        job.platform_fee_status = PaymentStatus.PAID
        if reference:
            job.selcom_reference = reference
        
        logger.info(f"Job {job.id}: platform fee marked as paid, ref={reference}")
        
        return job
    
    def mark_escrow_received(self, job: Job, reference: str) -> Job:
        """Mark that escrow payment (job price) has been received.
        
        Only for mobile_money payments. Customer has paid the full amount
        which is now held in escrow.
        """
        if job.payment_method != PaymentMethod.MOBILE_MONEY:
            raise ValueError("Escrow only applies to mobile money payments")
        
        job.provider_payment_status = PaymentStatus.HELD
        job.selcom_reference = reference
        
        logger.info(f"Job {job.id}: escrow received, ref={reference}")
        
        return job
    
    def release_provider_payment(self, job: Job) -> tuple[Job, int]:
        """Release payment to provider.
        
        For mobile_money: Trigger disbursement from escrow
        For cash: Just update status (provider already has cash)
        
        Returns:
            Tuple of (updated job, payout amount)
        """
        payout_amount = calculate_provider_payout(job.price_quote)
        
        if job.payment_method == PaymentMethod.MOBILE_MONEY:
            # TODO: Call Selcom disbursement API
            job.provider_payment_status = PaymentStatus.RELEASED
            logger.info(f"Job {job.id}: released {payout_amount} to provider")
        else:
            # Cash payment - provider already received payment
            job.provider_payment_status = PaymentStatus.PAID
            logger.info(f"Job {job.id}: cash payment marked complete")
        
        return job, payout_amount
    
    def get_payment_summary(self, job: Job) -> dict:
        """Get payment summary for a job."""
        return {
            "job_id": job.public_id,
            "job_price": job.price_quote,
            "platform_fee": job.platform_fee,
            "payment_method": job.payment_method.value if job.payment_method else "cash",
            "platform_fee_status": job.platform_fee_status.value if job.platform_fee_status else "pending",
            "provider_payment_status": job.provider_payment_status.value if job.provider_payment_status else "pending",
            "total_customer_pays": job.price_quote + job.platform_fee if job.payment_method == PaymentMethod.MOBILE_MONEY else job.platform_fee,
            "provider_receives": calculate_provider_payout(job.price_quote) if job.price_quote else 0,
        }
