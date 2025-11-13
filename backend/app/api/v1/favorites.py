from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy.orm import Session, joinedload

from app import deps
from app.models.user import User, ProviderProfile
from app.schemas.user import FavoriteProvider

router = APIRouter(prefix="/favorites", tags=["favorites"])


@router.get("/", response_model=list[FavoriteProvider])
def get_favorites(
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Get user's favorite providers"""
    favorites = db.execute(
        """
        SELECT
            f.provider_id,
            u.name as provider_name,
            u.avatar_url,
            pp.avg_rating,
            pp.jobs_completed,
            pp.hourly_rate,
            pp.categories,
            pp.bio
        FROM favorites f
        JOIN users u ON f.provider_id = u.id
        LEFT JOIN provider_profiles pp ON f.provider_id = pp.user_id
        WHERE f.user_id = :user_id
        ORDER BY f.created_at DESC
        """,
        {"user_id": current_user.id}
    ).mappings().all()

    return [
        {
            "provider_id": f["provider_id"],
            "provider_name": f["provider_name"],
            "avatar_url": f["avatar_url"],
            "avg_rating": f["avg_rating"] or 0,
            "jobs_completed": f["jobs_completed"] or 0,
            "hourly_rate": f["hourly_rate"],
            "categories": f["categories"] or [],
            "bio": f["bio"],
        }
        for f in favorites
    ]


@router.post("/{provider_id}", status_code=201)
def add_favorite(
    provider_id: int,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Add a provider to favorites"""
    # Check if provider exists
    provider = db.query(User).filter(User.id == provider_id, User.role == "provider").first()
    if not provider:
        raise HTTPException(status_code=404, detail="Provider not found")

    # Check if already favorited
    existing = db.execute(
        "SELECT id FROM favorites WHERE user_id = :user_id AND provider_id = :provider_id",
        {"user_id": current_user.id, "provider_id": provider_id}
    ).first()

    if existing:
        return {"message": "Already in favorites"}

    # Add to favorites
    db.execute(
        "INSERT INTO favorites (user_id, provider_id) VALUES (:user_id, :provider_id)",
        {"user_id": current_user.id, "provider_id": provider_id}
    )
    db.commit()

    return {"message": "Added to favorites"}


@router.delete("/{provider_id}", status_code=204)
def remove_favorite(
    provider_id: int,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Remove a provider from favorites"""
    result = db.execute(
        "DELETE FROM favorites WHERE user_id = :user_id AND provider_id = :provider_id",
        {"user_id": current_user.id, "provider_id": provider_id}
    )
    db.commit()

    if result.rowcount == 0:
        raise HTTPException(status_code=404, detail="Favorite not found")

    return None
