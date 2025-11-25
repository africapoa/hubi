import os
import uuid
from datetime import time as time_type
from pathlib import Path
from typing import List, Optional

from fastapi import APIRouter, Depends, File, Form, HTTPException, UploadFile, status
from sqlalchemy.orm import Session

from app import deps
from app.models.service import ServiceOffering, ServiceOfferingImage
from app.models.user import User
from app.schemas.service_offering import (
    ImageUploadResponse,
    ServiceImageResponse,
    ServiceOfferingCreate,
    ServiceOfferingResponse,
    ServiceOfferingUpdate,
)

router = APIRouter()

ALLOWED_EXTENSIONS = {".jpg", ".jpeg", ".png", ".webp"}
MAX_FILE_SIZE = 5 * 1024 * 1024  # 5MB


def parse_time(time_str: Optional[str]) -> Optional[time_type]:
    """Parse HH:MM string to time object"""
    if not time_str:
        return None
    try:
        hour, minute = map(int, time_str.split(':'))
        return time_type(hour=hour, minute=minute)
    except:
        return None


@router.post("/", response_model=ServiceOfferingResponse, status_code=status.HTTP_201_CREATED)
async def create_service_offering(
    offering: ServiceOfferingCreate,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user)
):
    """Create a new service offering for the current provider"""
    if not current_user.provider_profile:
        raise HTTPException(status_code=400, detail="User is not a provider")

    # Parse time strings
    available_from = parse_time(offering.available_from)
    available_to = parse_time(offering.available_to)

    db_offering = ServiceOffering(
        provider_profile_id=current_user.provider_profile.id,
        category_id=offering.category_id,
        name=offering.name,
        description=offering.description,
        price_tsh=offering.price_tsh,
        duration_minutes=offering.duration_minutes,
        available_from=available_from,
        available_to=available_to,
        display_order=offering.display_order
    )
    db.add(db_offering)
    db.commit()
    db.refresh(db_offering)

    return ServiceOfferingResponse.from_orm(db_offering)


@router.get("/", response_model=List[ServiceOfferingResponse])
async def list_my_service_offerings(
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
    include_inactive: bool = False
):
    """List current provider's service offerings"""
    if not current_user.provider_profile:
        raise HTTPException(status_code=400, detail="User is not a provider")

    query = db.query(ServiceOffering).filter(
        ServiceOffering.provider_profile_id == current_user.provider_profile.id
    )

    if not include_inactive:
        query = query.filter(ServiceOffering.is_active == True)

    offerings = query.order_by(ServiceOffering.display_order).all()

    return [ServiceOfferingResponse.from_orm(o) for o in offerings]


@router.get("/{offering_id}", response_model=ServiceOfferingResponse)
async def get_service_offering(
    offering_id: int,
    db: Session = Depends(deps.get_db_session)
):
    """Get a specific service offering"""
    offering = db.query(ServiceOffering).filter(ServiceOffering.id == offering_id).first()
    if not offering:
        raise HTTPException(status_code=404, detail="Service offering not found")

    return ServiceOfferingResponse.from_orm(offering)


@router.put("/{offering_id}", response_model=ServiceOfferingResponse)
async def update_service_offering(
    offering_id: int,
    offering_update: ServiceOfferingUpdate,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user)
):
    """Update a service offering"""
    db_offering = db.query(ServiceOffering).filter(
        ServiceOffering.id == offering_id,
        ServiceOffering.provider_profile_id == current_user.provider_profile.id
    ).first()

    if not db_offering:
        raise HTTPException(status_code=404, detail="Service offering not found")

    # Update fields
    update_data = offering_update.dict(exclude_unset=True)

    # Parse time strings if provided
    if 'available_from' in update_data:
        update_data['available_from'] = parse_time(update_data['available_from'])
    if 'available_to' in update_data:
        update_data['available_to'] = parse_time(update_data['available_to'])

    for key, value in update_data.items():
        setattr(db_offering, key, value)

    db.commit()
    db.refresh(db_offering)

    return ServiceOfferingResponse.from_orm(db_offering)


@router.delete("/{offering_id}", status_code=status.HTTP_204_NO_CONTENT)
async def delete_service_offering(
    offering_id: int,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user)
):
    """Delete a service offering"""
    db_offering = db.query(ServiceOffering).filter(
        ServiceOffering.id == offering_id,
        ServiceOffering.provider_profile_id == current_user.provider_profile.id
    ).first()

    if not db_offering:
        raise HTTPException(status_code=404, detail="Service offering not found")

    # Delete associated images from filesystem
    for image in db_offering.images:
        image_path = Path("app") / image.image_url.lstrip("/")
        if image_path.exists():
            image_path.unlink()

    db.delete(db_offering)
    db.commit()


@router.post("/{offering_id}/images", response_model=ImageUploadResponse)
async def upload_service_image(
    offering_id: int,
    file: UploadFile = File(...),
    caption: Optional[str] = Form(None),
    is_primary: bool = Form(False),
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user)
):
    """Upload an image for a service offering"""

    # Verify ownership
    db_offering = db.query(ServiceOffering).filter(
        ServiceOffering.id == offering_id,
        ServiceOffering.provider_profile_id == current_user.provider_profile.id
    ).first()

    if not db_offering:
        raise HTTPException(status_code=404, detail="Service offering not found")

    # Validate file extension
    ext = Path(file.filename).suffix.lower()
    if ext not in ALLOWED_EXTENSIONS:
        raise HTTPException(
            status_code=400,
            detail=f"Invalid file type. Allowed: {', '.join(ALLOWED_EXTENSIONS)}"
        )

    # Read and validate file size
    contents = await file.read()
    if len(contents) > MAX_FILE_SIZE:
        raise HTTPException(status_code=400, detail="File too large (max 5MB)")

    # Get image dimensions (optional - requires Pillow)
    width, height = None, None
    try:
        from PIL import Image
        from io import BytesIO
        image = Image.open(BytesIO(contents))
        width, height = image.size
    except ImportError:
        # Pillow not installed, skip dimension detection
        pass
    except:
        # Failed to read image dimensions
        pass

    # Save file
    upload_dir = Path("app/static/uploads/services")
    upload_dir.mkdir(parents=True, exist_ok=True)

    unique_filename = f"service_{offering_id}_{uuid.uuid4()}{ext}"
    file_path = upload_dir / unique_filename

    with open(file_path, "wb") as f:
        f.write(contents)

    # If setting as primary, unset other primary images
    if is_primary:
        db.query(ServiceOfferingImage).filter(
            ServiceOfferingImage.service_offering_id == offering_id,
            ServiceOfferingImage.is_primary == True
        ).update({"is_primary": False})

    # Calculate next display order
    max_order = db.query(ServiceOfferingImage.display_order).filter(
        ServiceOfferingImage.service_offering_id == offering_id
    ).order_by(ServiceOfferingImage.display_order.desc()).first()

    next_order = (max_order[0] + 1) if max_order and max_order[0] is not None else 0

    # Create database record
    image_url = f"/static/uploads/services/{unique_filename}"
    db_image = ServiceOfferingImage(
        service_offering_id=offering_id,
        image_url=image_url,
        caption=caption,
        display_order=next_order,
        file_size_bytes=len(contents),
        width_px=width,
        height_px=height,
        is_primary=is_primary
    )

    db.add(db_image)
    db.commit()
    db.refresh(db_image)

    return ImageUploadResponse(
        id=db_image.id,
        image_url=image_url,
        message="Image uploaded successfully"
    )


@router.delete("/{offering_id}/images/{image_id}", status_code=status.HTTP_204_NO_CONTENT)
async def delete_service_image(
    offering_id: int,
    image_id: int,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user)
):
    """Delete a service image"""

    # Verify offering ownership
    db_offering = db.query(ServiceOffering).filter(
        ServiceOffering.id == offering_id,
        ServiceOffering.provider_profile_id == current_user.provider_profile.id
    ).first()

    if not db_offering:
        raise HTTPException(status_code=404, detail="Service offering not found")

    # Get image
    db_image = db.query(ServiceOfferingImage).filter(
        ServiceOfferingImage.id == image_id,
        ServiceOfferingImage.service_offering_id == offering_id
    ).first()

    if not db_image:
        raise HTTPException(status_code=404, detail="Image not found")

    # Delete file from filesystem
    file_path = Path("app") / db_image.image_url.lstrip("/")
    if file_path.exists():
        file_path.unlink()

    db.delete(db_image)
    db.commit()


@router.put("/{offering_id}/images/{image_id}", response_model=ServiceImageResponse)
async def update_service_image(
    offering_id: int,
    image_id: int,
    caption: Optional[str] = Form(None),
    display_order: Optional[int] = Form(None),
    is_primary: Optional[bool] = Form(None),
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user)
):
    """Update service image metadata (caption, order, primary status)"""

    # Verify offering ownership
    db_offering = db.query(ServiceOffering).filter(
        ServiceOffering.id == offering_id,
        ServiceOffering.provider_profile_id == current_user.provider_profile.id
    ).first()

    if not db_offering:
        raise HTTPException(status_code=404, detail="Service offering not found")

    # Get image
    db_image = db.query(ServiceOfferingImage).filter(
        ServiceOfferingImage.id == image_id,
        ServiceOfferingImage.service_offering_id == offering_id
    ).first()

    if not db_image:
        raise HTTPException(status_code=404, detail="Image not found")

    # Update fields
    if caption is not None:
        db_image.caption = caption
    if display_order is not None:
        db_image.display_order = display_order
    if is_primary is not None:
        if is_primary:
            # Unset other primary images
            db.query(ServiceOfferingImage).filter(
                ServiceOfferingImage.service_offering_id == offering_id,
                ServiceOfferingImage.id != image_id,
                ServiceOfferingImage.is_primary == True
            ).update({"is_primary": False})
        db_image.is_primary = is_primary

    db.commit()
    db.refresh(db_image)

    return db_image
