import os
from uuid import uuid4
from pathlib import Path
from typing import Optional

from fastapi import APIRouter, Depends, File, UploadFile, HTTPException
from pydantic import BaseModel
from sqlalchemy.orm import Session

from app import deps
from app.config import get_settings
from app.models.user import User
from app.schemas.common import MessageResponse

router = APIRouter(prefix="/uploads", tags=["uploads"])
settings = get_settings()


class PhotoUploadResponse(BaseModel):
    photo_url: str
    message: str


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
