"""Platform fee calculation logic."""

from app.config import get_settings


def get_fee_tiers() -> list[dict]:
    """Get the current fee tier configuration.
    
    Returns list of tiers with max_amount and fee.
    Last tier has max_amount=None (for amounts above all thresholds).
    """
    settings = get_settings()
    return [
        {"max_amount": settings.platform_fee_tier_1_max, "fee": settings.platform_fee_tier_1_fee},
        {"max_amount": settings.platform_fee_tier_2_max, "fee": settings.platform_fee_tier_2_fee},
        {"max_amount": None, "fee": settings.platform_fee_tier_3_fee},
    ]


def calculate_platform_fee(job_price: int) -> int:
    """Calculate platform fee based on job price.
    
    Fee tiers (configurable):
    - Up to 100,000 TZS: 1,000 TZS
    - 100,001 - 200,000 TZS: 2,000 TZS
    - Above 200,000 TZS: 4,000 TZS
    
    Args:
        job_price: The job price in TZS
        
    Returns:
        Platform fee in TZS
    """
    if job_price <= 0:
        return 0
    
    tiers = get_fee_tiers()
    
    for tier in tiers:
        if tier["max_amount"] is None or job_price <= tier["max_amount"]:
            return tier["fee"]
    
    # Fallback to last tier
    return tiers[-1]["fee"]


def calculate_provider_payout(job_price: int) -> int:
    """Calculate how much provider receives after disbursement.
    
    In Option 4 (current): Provider gets 100% of job price
    In Option 3 (future): Provider gets 98.5% of job price
    
    Args:
        job_price: The job price in TZS
        
    Returns:
        Provider payout amount in TZS
    """
    settings = get_settings()
    return int(job_price * settings.provider_disbursement_rate)
