from datetime import time
from typing import Optional
from pydantic import BaseModel


class ServiceImageResponse(BaseModel):
    id: int
    url: str
    caption: Optional[str] = None
    display_order: int
    file_size_bytes: Optional[int] = None
    width_px: Optional[int] = None
    height_px: Optional[int] = None
    is_primary: bool

    class Config:
        from_attributes = True


class ServiceCategoryResponse(BaseModel):
    id: int
    slug: str
    name_en: str
    name_sw: str
    icon: Optional[str] = None
    service_type: str

    class Config:
        from_attributes = True


class ServiceOfferingCreate(BaseModel):
    category_id: Optional[int] = None
    name: str
    description: Optional[str] = None
    price_tsh: Optional[int] = None
    duration_minutes: Optional[int] = None
    available_from: Optional[str] = None  # HH:MM format
    available_to: Optional[str] = None    # HH:MM format
    display_order: int = 0


class ServiceOfferingUpdate(BaseModel):
    name: Optional[str] = None
    description: Optional[str] = None
    price_tsh: Optional[int] = None
    duration_minutes: Optional[int] = None
    available_from: Optional[str] = None
    available_to: Optional[str] = None
    display_order: Optional[int] = None
    is_active: Optional[bool] = None


class ServiceOfferingResponse(BaseModel):
    id: int
    provider_profile_id: int
    category_id: Optional[int]
    name: str
    description: Optional[str]
    price_tsh: Optional[int]
    duration_minutes: Optional[int]
    available_from: Optional[str]  # Will be formatted as HH:MM
    available_to: Optional[str]    # Will be formatted as HH:MM
    display_order: int
    is_active: bool
    images: list[ServiceImageResponse] = []

    class Config:
        from_attributes = True

    @classmethod
    def from_orm(cls, obj):
        # Convert time objects to string format
        # Convert images relationship to ServiceImageResponse list
        images_data = [
            ServiceImageResponse(
                id=img.id,
                url=img.image_url,
                caption=img.caption,
                display_order=img.display_order,
                file_size_bytes=img.file_size_bytes,
                width_px=img.width_px,
                height_px=img.height_px,
                is_primary=img.is_primary
            )
            for img in obj.images
        ]
        data = {
            **obj.__dict__,
            'available_from': obj.available_from.strftime('%H:%M') if obj.available_from else None,
            'available_to': obj.available_to.strftime('%H:%M') if obj.available_to else None,
            'images': images_data
        }
        return cls(**data)


class ImageUploadResponse(BaseModel):
    id: int
    image_url: str
    message: str
