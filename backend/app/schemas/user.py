from datetime import datetime
from typing import Literal, Optional

from pydantic import BaseModel, EmailStr, Field

from app.models.user import AuthProvider, KYCStatus, UserRole


class UserCreate(BaseModel):
    name: str
    email: EmailStr
    phone: str = Field(min_length=6)
    password: str = Field(min_length=6)
    role: Literal["customer", "provider"] = "customer"


class UserLogin(BaseModel):
    email: EmailStr
    password: str


class OTPRequest(BaseModel):
    phone: str


class OTPVerify(BaseModel):
    phone: str
    code: str


class AddressBase(BaseModel):
    label: Optional[str] = None
    line1: Optional[str] = None
    ward: Optional[str] = None
    district: Optional[str] = None
    region: Optional[str] = None
    lat: Optional[str] = None
    lng: Optional[str] = None


class AddressCreate(AddressBase):
    pass


class Address(AddressBase):
    id: int

    class Config:
        from_attributes = True


class ProviderProfileBase(BaseModel):
    categories: list[str] = []
    hourly_rate: Optional[int] = None
    service_area_geojson: Optional[str] = None
    bio: Optional[str] = None
    years_experience: Optional[int] = None
    business_address: Optional[str] = None
    business_location_lat: Optional[float] = None
    business_location_lng: Optional[float] = None
    accepts_home_visits: bool = True
    accepts_at_location: bool = False


class ProviderProfileCreate(ProviderProfileBase):
    pass


class ProviderProfile(ProviderProfileBase):
    id: int
    avg_rating: int
    jobs_completed: int
    is_featured: bool
    cover_photo_url: Optional[str] = None

    class Config:
        from_attributes = True


class User(BaseModel):
    id: int
    role: UserRole
    name: str
    phone: Optional[str] = None
    email: EmailStr
    avatar_url: Optional[str]
    cover_photo_url: Optional[str] = None
    languages: list[str] = []
    is_verified: bool
    kyc_status: KYCStatus
    created_at: datetime
    provider_profile: Optional[ProviderProfile]
    auth_provider: AuthProvider = AuthProvider.PASSWORD

    class Config:
        from_attributes = True


class TokenPair(BaseModel):
    access_token: str
    refresh_token: str
    token_type: str = "bearer"


class RefreshTokenRequest(BaseModel):
    refresh_token: str


class GoogleOAuthRequest(BaseModel):
    id_token: str


class ProviderRegistrationRequest(BaseModel):
    business_name: str
    categories: list[str] = Field(min_length=1)
    bio: str
    service_area: str
    years_experience: int = Field(ge=0)
    # Service location fields
    business_address: Optional[str] = None
    business_location_lat: Optional[float] = None
    business_location_lng: Optional[float] = None
    accepts_home_visits: bool = True
    accepts_at_location: bool = False


class FavoriteProvider(BaseModel):
    provider_id: int
    provider_name: str
    avatar_url: Optional[str] = None
    avg_rating: int
    jobs_completed: int
    hourly_rate: Optional[int] = None
    categories: list[str] = []
    bio: Optional[str] = None
