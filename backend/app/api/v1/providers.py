from fastapi import APIRouter, Depends, HTTPException, Query
from sqlalchemy.orm import Session

from app import deps
from app.models.user import ProviderProfile, User, UserRole
from app.schemas.user import ProviderProfileCreate

router = APIRouter(prefix="/providers", tags=["providers"])


@router.get("/")
def list_providers(
    db: Session = Depends(deps.get_db_session),
    category: str | None = Query(default=None),
) -> list[dict]:
    query = (
        db.query(User)
        .outerjoin(ProviderProfile, ProviderProfile.user_id == User.id)
        .filter(User.role == UserRole.PROVIDER)
    )
    if category:
        query = query.filter(
            ProviderProfile.categories.contains([category])  # type: ignore[arg-type]
        )

    providers = query.limit(50).all()
    return [
        {
            "id": p.id,
            "name": p.name,
            "avg_rating": p.provider_profile.avg_rating if p.provider_profile else 0,
        }
        for p in providers
    ]


@router.post("/me", response_model=dict)
def upsert_provider_profile(
    payload: ProviderProfileCreate,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    if current_user.role != UserRole.PROVIDER:
        raise HTTPException(status_code=403, detail="Not a provider")

    profile = (
        db.query(ProviderProfile).filter(ProviderProfile.user_id == current_user.id).first()
    )
    if not profile:
        profile = ProviderProfile(user_id=current_user.id)
        db.add(profile)

    for field, value in payload.dict(exclude_unset=True).items():
        setattr(profile, field, value)

    db.commit()
    db.refresh(profile)
    return {"message": "Profile updated"}
