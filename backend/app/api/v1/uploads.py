import os
from uuid import uuid4
from pathlib import Path
from typing import Optional, List

from fastapi import APIRouter, Depends, File, UploadFile, HTTPException, Query
from pydantic import BaseModel
from sqlalchemy.orm import Session

from app import deps
from app.config import get_settings
from app.models.user import User, ProviderProfile
from app.models.service import ServiceOffering, ServiceOfferingImage
from app.schemas.common import MessageResponse

router = APIRouter(prefix="/uploads", tags=["uploads"])
settings = get_settings()


class PhotoUploadResponse(BaseModel):
    photo_url: str
    message: str


class ServiceImageResponse(BaseModel):
    id: int
    image_url: str
    caption: Optional[str]
    display_order: int
    is_primary: bool

    class Config:
        from_attributes = True


class ServiceImagesListResponse(BaseModel):
    images: List[ServiceImageResponse]
    count: int


@router.post("/presign", response_model=MessageResponse)
def presign(_: User = Depends(deps.get_current_user)):
    fake_url = f"https://minio.local/{uuid4()}"
    return MessageResponse(message=fake_url)


@router.post("/photo", response_model=PhotoUploadResponse)
async def upload_photo(
    file: UploadFile = File(...),
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Upload user profile photo"""

    # Validate file type
    allowed_types = ["image/jpeg", "image/jpg", "image/png", "image/webp"]
    if file.content_type not in allowed_types:
        raise HTTPException(
            status_code=400,
            detail=f"Invalid file type. Allowed types: {', '.join(allowed_types)}"
        )

    # Validate file size (max 5MB)
    max_size = 5 * 1024 * 1024  # 5MB in bytes
    contents = await file.read()
    if len(contents) > max_size:
        raise HTTPException(
            status_code=400,
            detail="File size exceeds 5MB limit"
        )

    # Generate unique filename
    file_extension = Path(file.filename).suffix.lower()
    unique_filename = f"user_{current_user.id}_{uuid4()}{file_extension}"

    # Create uploads directory if it doesn't exist
    upload_dir = Path("app/static/uploads/photos")
    upload_dir.mkdir(parents=True, exist_ok=True)

    # Save file
    file_path = upload_dir / unique_filename
    with open(file_path, "wb") as f:
        f.write(contents)

    # Generate public URL
    photo_url = f"/static/uploads/photos/{unique_filename}"

    # Update user's avatar_url in database
    current_user.avatar_url = photo_url
    db.commit()
    db.refresh(current_user)

    return PhotoUploadResponse(
        photo_url=photo_url,
        message="Photo uploaded successfully"
    )


@router.post("/cover-photo", response_model=PhotoUploadResponse)
async def upload_cover_photo(
    file: UploadFile = File(...),
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Upload user cover photo for profile background"""

    # Validate file type
    allowed_types = ["image/jpeg", "image/jpg", "image/png", "image/webp"]
    if file.content_type not in allowed_types:
        raise HTTPException(
            status_code=400,
            detail=f"Invalid file type. Allowed types: {', '.join(allowed_types)}"
        )

    # Validate file size (max 10MB for cover photos)
    max_size = 10 * 1024 * 1024  # 10MB in bytes
    contents = await file.read()
    if len(contents) > max_size:
        raise HTTPException(
            status_code=400,
            detail="File size exceeds 10MB limit"
        )

    # Generate unique filename
    file_extension = Path(file.filename).suffix.lower()
    unique_filename = f"cover_{current_user.id}_{uuid4()}{file_extension}"

    # Create uploads directory if it doesn't exist
    upload_dir = Path("app/static/uploads/covers")
    upload_dir.mkdir(parents=True, exist_ok=True)

    # Save file
    file_path = upload_dir / unique_filename
    with open(file_path, "wb") as f:
        f.write(contents)

    # Generate public URL
    photo_url = f"/static/uploads/covers/{unique_filename}"

    # Update user's cover_photo_url in database
    current_user.cover_photo_url = photo_url
    db.commit()
    db.refresh(current_user)

    return PhotoUploadResponse(
        photo_url=photo_url,
        message="Cover photo uploaded successfully"
    )


# ==================== Service Portfolio Images ====================

@router.post("/service-image/{service_offering_id}", response_model=ServiceImageResponse)
async def upload_service_image(
    service_offering_id: int,
    file: UploadFile = File(...),
    caption: Optional[str] = None,
    is_primary: bool = False,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Upload a portfolio image for a service offering"""

    # Verify the service offering exists and belongs to the current user
    service_offering = db.query(ServiceOffering).filter(
        ServiceOffering.id == service_offering_id
    ).first()

    if not service_offering:
        raise HTTPException(status_code=404, detail="Huduma haijapatikana")

    # Check if user owns this service offering via provider profile
    provider_profile = db.query(ProviderProfile).filter(
        ProviderProfile.id == service_offering.provider_profile_id,
        ProviderProfile.user_id == current_user.id
    ).first()

    if not provider_profile:
        raise HTTPException(status_code=403, detail="Huna ruhusa ya kubadilisha huduma hii")

    # Validate file type
    allowed_types = ["image/jpeg", "image/jpg", "image/png", "image/webp"]
    if file.content_type not in allowed_types:
        raise HTTPException(
            status_code=400,
            detail=f"Aina ya faili hairuhusiwi. Aina zinazoruhusiwa: {', '.join(allowed_types)}"
        )

    # Validate file size (max 5MB)
    max_size = 5 * 1024 * 1024
    contents = await file.read()
    if len(contents) > max_size:
        raise HTTPException(status_code=400, detail="Faili kubwa mno. Kiwango cha juu ni 5MB")

    # Check image limit per service (max 10 images)
    existing_count = db.query(ServiceOfferingImage).filter(
        ServiceOfferingImage.service_offering_id == service_offering_id
    ).count()

    if existing_count >= 10:
        raise HTTPException(status_code=400, detail="Umefika kiwango cha juu cha picha 10 kwa huduma")

    # Generate unique filename
    file_extension = Path(file.filename).suffix.lower() if file.filename else ".jpg"
    unique_filename = f"service_{service_offering_id}_{uuid4()}{file_extension}"

    # Create uploads directory
    upload_dir = Path("app/static/uploads/services")
    upload_dir.mkdir(parents=True, exist_ok=True)

    # Save file
    file_path = upload_dir / unique_filename
    with open(file_path, "wb") as f:
        f.write(contents)

    # Generate public URL
    image_url = f"/static/uploads/services/{unique_filename}"

    # If this is set as primary, unset any existing primary
    if is_primary:
        db.query(ServiceOfferingImage).filter(
            ServiceOfferingImage.service_offering_id == service_offering_id,
            ServiceOfferingImage.is_primary == True
        ).update({"is_primary": False})

    # Get next display order
    max_order = db.query(ServiceOfferingImage).filter(
        ServiceOfferingImage.service_offering_id == service_offering_id
    ).count()

    # Create database record
    service_image = ServiceOfferingImage(
        service_offering_id=service_offering_id,
        image_url=image_url,
        caption=caption,
        display_order=max_order,
        file_size_bytes=len(contents),
        is_primary=is_primary or (existing_count == 0)  # First image is always primary
    )

    db.add(service_image)
    db.commit()
    db.refresh(service_image)

    return ServiceImageResponse(
        id=service_image.id,
        image_url=service_image.image_url,
        caption=service_image.caption,
        display_order=service_image.display_order,
        is_primary=service_image.is_primary
    )


@router.get("/service-images/{service_offering_id}", response_model=ServiceImagesListResponse)
async def list_service_images(
    service_offering_id: int,
    db: Session = Depends(deps.get_db_session),
):
    """Get all portfolio images for a service offering"""

    # Verify the service offering exists
    service_offering = db.query(ServiceOffering).filter(
        ServiceOffering.id == service_offering_id
    ).first()

    if not service_offering:
        raise HTTPException(status_code=404, detail="Huduma haijapatikana")

    images = db.query(ServiceOfferingImage).filter(
        ServiceOfferingImage.service_offering_id == service_offering_id
    ).order_by(ServiceOfferingImage.display_order).all()

    return ServiceImagesListResponse(
        images=[ServiceImageResponse(
            id=img.id,
            image_url=img.image_url,
            caption=img.caption,
            display_order=img.display_order,
            is_primary=img.is_primary
        ) for img in images],
        count=len(images)
    )


@router.delete("/service-image/{image_id}", response_model=MessageResponse)
async def delete_service_image(
    image_id: int,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    """Delete a service portfolio image"""

    # Get the image
    service_image = db.query(ServiceOfferingImage).filter(
        ServiceOfferingImage.id == image_id
    ).first()

    if not service_image:
        raise HTTPException(status_code=404, detail="Picha haijapatikana")

    # Verify ownership via service offering -> provider profile -> user
    service_offering = db.query(ServiceOffering).filter(
        ServiceOffering.id == service_image.service_offering_id
    ).first()

    provider_profile = db.query(ProviderProfile).filter(
        ProviderProfile.id == service_offering.provider_profile_id,
        ProviderProfile.user_id == current_user.id
    ).first()

    if not provider_profile:
        raise HTTPException(status_code=403, detail="Huna ruhusa ya kufuta picha hii")

    was_primary = service_image.is_primary

    # Delete file from disk
    try:
        file_path = Path("app") / service_image.image_url.lstrip("/")
        if file_path.exists():
            file_path.unlink()
    except Exception:
        pass  # File might not exist, continue anyway

    # Delete from database
    db.delete(service_image)
    db.commit()

    # If deleted image was primary, set another as primary
    if was_primary:
        next_image = db.query(ServiceOfferingImage).filter(
            ServiceOfferingImage.service_offering_id == service_image.service_offering_id
        ).order_by(ServiceOfferingImage.display_order).first()

        if next_image:
            next_image.is_primary = True
            db.commit()

    return MessageResponse(message="Picha imefutwa")
