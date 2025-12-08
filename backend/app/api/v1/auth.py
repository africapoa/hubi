import random
import secrets
import string
from datetime import datetime

from fastapi import APIRouter, Depends, HTTPException, status
from google.auth.transport import requests as google_requests
from google.oauth2 import id_token as google_id_token
from jose import jwt
from sqlalchemy.orm import Session

from app import deps
from app.config import get_settings, to_full_url
from app.core.security import (
    create_access_token,
    create_refresh_token,
    hash_password,
    verify_and_update_password,
    verify_password,
)
from app.models.otp import OTP
from app.models.user import AuthProvider, ProviderProfile, User, UserRole
from app.schemas.user import (
    GoogleOAuthRequest,
    OTPRequest,
    OTPVerify,
    ProviderRegistrationRequest,
    RefreshTokenRequest,
    TokenPair,
    UserCreate,
    UserLogin,
)
from app.services.sms import get_sms_provider

router = APIRouter(prefix="/auth", tags=["auth"])
settings = get_settings()


def _generate_otp() -> str:
    return "".join(random.choices(string.digits, k=6))


@router.post("/signup", response_model=TokenPair, status_code=201)
def signup(payload: UserCreate, db: Session = Depends(deps.get_db_session)):
    exists = db.query(User).filter(
        (User.email == payload.email) | (User.phone == payload.phone)
    ).first()
    if exists:
        raise HTTPException(status_code=400, detail="User already exists")

    hashed = hash_password(payload.password)
    user = User(
        name=payload.name,
        email=payload.email,
        phone=payload.phone,
        hashed_password=hashed,
        role=UserRole(payload.role),
        auth_provider=AuthProvider.PASSWORD,
    )
    db.add(user)
    db.commit()
    db.refresh(user)

    return TokenPair(
        access_token=create_access_token(str(user.id)),
        refresh_token=create_refresh_token(str(user.id)),
    )


@router.post("/login", response_model=TokenPair)
def login(payload: UserLogin, db: Session = Depends(deps.get_db_session)):
    user = db.query(User).filter(User.email == payload.email).first()
    if not user:
        raise HTTPException(status_code=401, detail="Invalid credentials")

    verified, new_hash = verify_and_update_password(payload.password, user.hashed_password)
    if not verified:
        raise HTTPException(status_code=401, detail="Invalid credentials")

    if new_hash:
        user.hashed_password = new_hash
        db.add(user)
        db.commit()

    return TokenPair(
        access_token=create_access_token(str(user.id)),
        refresh_token=create_refresh_token(str(user.id)),
    )


@router.post("/oauth/google", response_model=TokenPair)
def google_oauth(payload: GoogleOAuthRequest, db: Session = Depends(deps.get_db_session)):
    if not settings.google_client_id:
        raise HTTPException(status_code=500, detail="Google OAuth not configured")

    try:
        id_info = google_id_token.verify_oauth2_token(
            payload.id_token,
            google_requests.Request(),
            settings.google_client_id,
        )
    except ValueError as exc:
        raise HTTPException(status_code=401, detail="Invalid Google token") from exc

    subject = id_info.get("sub")
    email = id_info.get("email")
    name = id_info.get("name") or (email.split("@")[0] if email else "Google User")
    avatar = id_info.get("picture")
    email_verified = bool(id_info.get("email_verified"))

    if not subject:
        raise HTTPException(status_code=400, detail="Google token missing subject")
    if not email:
        raise HTTPException(status_code=400, detail="Google account missing email scope")

    user = (
        db.query(User)
        .filter(User.auth_provider == AuthProvider.GOOGLE, User.provider_subject == subject)
        .first()
    )

    if not user:
        user = db.query(User).filter(User.email == email).first()

    if user:
        user.provider_subject = user.provider_subject or subject
        user.auth_provider = AuthProvider.GOOGLE
        if avatar:
            user.avatar_url = avatar
        if email_verified:
            user.is_verified = True
        if not user.name and name:
            user.name = name
    else:
        random_secret = secrets.token_urlsafe(32)
        user = User(
            name=name,
            email=email,
            phone=None,
            hashed_password=hash_password(random_secret),
            role=UserRole.CUSTOMER,
            avatar_url=avatar,
            is_verified=email_verified,
            auth_provider=AuthProvider.GOOGLE,
            provider_subject=subject,
        )
        db.add(user)

    db.commit()
    db.refresh(user)

    return TokenPair(
        access_token=create_access_token(str(user.id)),
        refresh_token=create_refresh_token(str(user.id)),
    )


@router.post("/otp/request", status_code=202)
def request_otp(payload: OTPRequest, db: Session = Depends(deps.get_db_session)):
    code = _generate_otp()
    hashed = hash_password(code)

    otp = OTP(phone=payload.phone, code_hash=hashed)
    db.add(otp)
    db.commit()

    sms = get_sms_provider()
    # SMS Retriever API format: <#> Hubi OTP yako ni: 123456\n\nHH6kbWypgS5
    sms_message = f"<#> Hubi OTP yako ni: {code}\n\nHH6kbWypgS5"
    sms.send(payload.phone, sms_message)
    return {"message": "OTP sent"}


@router.post("/otp/verify", response_model=TokenPair)
def verify_otp(payload: OTPVerify, db: Session = Depends(deps.get_db_session)):
    otp = (
        db.query(OTP)
        .filter(OTP.phone == payload.phone)
        .order_by(OTP.id.desc())
        .first()
    )
    if not otp or otp.expires_at < datetime.utcnow():
        raise HTTPException(status_code=400, detail="OTP expired")

    if not verify_password(payload.code, otp.code_hash):
        otp.attempts += 1
        db.commit()
        raise HTTPException(status_code=400, detail="Invalid OTP")

    user = db.query(User).filter(User.phone == payload.phone).first()
    if not user:
        raise HTTPException(status_code=404, detail="User not found")

    user.is_verified = True
    db.delete(otp)
    db.commit()
    return TokenPair(
        access_token=create_access_token(str(user.id)),
        refresh_token=create_refresh_token(str(user.id)),
    )


@router.post("/request-otp")
def request_otp_mobile(payload: OTPRequest, db: Session = Depends(deps.get_db_session)):
    """
    Mobile-friendly OTP request endpoint.
    Creates user if doesn't exist, sends OTP.
    """
    code = _generate_otp()
    hashed = hash_password(code)

    # Create or get user
    user = db.query(User).filter(User.phone == payload.phone).first()
    if not user:
        # Auto-create customer account for new phone numbers
        user = User(
            name=f"User {payload.phone[-4:]}",
            phone=payload.phone,
            email=None,
            hashed_password=hash_password(secrets.token_urlsafe(32)),
            role=UserRole.CUSTOMER,
            auth_provider=AuthProvider.OTP,
        )
        db.add(user)
        db.commit()
        db.refresh(user)

    # Store OTP
    otp = OTP(phone=payload.phone, code_hash=hashed)
    db.add(otp)
    db.commit()

    # Send SMS with SMS Retriever API format
    # Format: <#> Message with keyword and OTP\n\nAPP_HASH
    try:
        sms = get_sms_provider()
        # SMS Retriever API format: <#> Hubi OTP yako ni: 123456\n\nHH6kbWypgS5
        sms_message = f"<#> Hubi OTP yako ni: {code}\n\nHH6kbWypgS5"
        sms.send(payload.phone, sms_message)
        return {"success": True, "message": "OTP tumemtumia"}
    except Exception as e:
        return {"success": False, "message": f"Imeshindwa kutuma SMS: {str(e)}"}


@router.post("/verify-otp")
def verify_otp_mobile(payload: OTPVerify, db: Session = Depends(deps.get_db_session)):
    """
    Mobile-friendly OTP verification endpoint.
    Returns user data along with tokens.
    """
    # DEV BYPASS: Accept "000000" as valid OTP in development
    if payload.code == "000000" and settings.app_env != "production":
        user = db.query(User).filter(User.phone == payload.phone).first()
        if user:
            access_token = create_access_token(str(user.id))
            refresh_token = create_refresh_token(str(user.id))
            return {
                "success": True,
                "message": "Umeingia kikamilifu (DEV)",
                "token": access_token,
                "refresh_token": refresh_token,
                "user": {
                    "id": str(user.id),
                    "phone_number": user.phone,
                    "name": user.name,
                    "email": user.email,
                    "photo_url": to_full_url(user.avatar_url) if hasattr(user, 'avatar_url') else None,
                    "cover_photo_url": to_full_url(user.cover_photo_url) if hasattr(user, 'cover_photo_url') else None,
                    "role": user.role.value if user.role else "customer",
                },
            }

    otp = (
        db.query(OTP)
        .filter(OTP.phone == payload.phone)
        .order_by(OTP.id.desc())
        .first()
    )
    if not otp or otp.expires_at < datetime.utcnow():
        return {"success": False, "message": "OTP imekwisha muda", "token": None, "user": None}

    if not verify_password(payload.code, otp.code_hash):
        otp.attempts += 1
        db.commit()
        return {"success": False, "message": "OTP si sahihi", "token": None, "user": None}

    user = db.query(User).filter(User.phone == payload.phone).first()
    if not user:
        return {"success": False, "message": "Mtumiaji hakupatikana", "token": None, "user": None}

    # Mark user as verified
    user.is_verified = True
    db.delete(otp)
    db.commit()
    db.refresh(user)

    # Create tokens (access + refresh for sliding sessions)
    access_token = create_access_token(str(user.id))
    refresh_token = create_refresh_token(str(user.id))

    return {
        "success": True,
        "message": "Umeingia kikamilifu",
        "token": access_token,
        "refresh_token": refresh_token,
        "user": {
            "id": str(user.id),
            "phone_number": user.phone,
            "name": user.name,
            "email": user.email,
            "photo_url": to_full_url(user.avatar_url),
            "cover_photo_url": to_full_url(user.cover_photo_url),
            "role": user.role.value if user.role else "customer",
        }
    }


@router.post("/refresh", response_model=TokenPair)
def refresh_token(payload: RefreshTokenRequest):
    try:
        token_payload = jwt.decode(
            payload.refresh_token,
            settings.jwt_refresh_secret,
            algorithms=[settings.jwt_algorithm],
        )
    except Exception as exc:  # noqa: BLE001
        raise HTTPException(status_code=401, detail="Invalid refresh token") from exc

    if token_payload.get("type") != "refresh":
        raise HTTPException(status_code=401, detail="Invalid token type")

    user_id = token_payload.get("sub")
    return TokenPair(
        access_token=create_access_token(user_id),
        refresh_token=create_refresh_token(user_id),
    )


@router.post("/register-as-provider")
def register_as_provider(
    payload: ProviderRegistrationRequest,
    current_user: User = Depends(deps.get_current_user),
    db: Session = Depends(deps.get_db_session),
):
    """
    Register an existing customer user as a provider.
    Creates a provider profile and upgrades user role to PROVIDER.
    """
    # Check if user is already a provider
    if current_user.role == UserRole.PROVIDER:
        return {
            "success": False,
            "message": "Tayari wewe ni mtoa huduma"
        }

    # Check if provider profile already exists
    if current_user.provider_profile:
        return {
            "success": False,
            "message": "Profaili ya mtoa huduma tayari ipo"
        }

    # Create provider profile
    provider_profile = ProviderProfile(
        user_id=current_user.id,
        categories=payload.categories,
        bio=payload.bio,
        years_experience=payload.years_experience,
        service_area_geojson=payload.service_area,
        business_address=payload.business_address,
        business_location_lat=payload.business_location_lat,
        business_location_lng=payload.business_location_lng,
        accepts_home_visits=payload.accepts_home_visits,
        accepts_at_location=payload.accepts_at_location,
    )

    # Update user role to provider
    current_user.role = UserRole.PROVIDER

    # Update user name with business name if provided
    if payload.business_name:
        current_user.name = payload.business_name

    db.add(provider_profile)
    db.add(current_user)
    db.commit()
    db.refresh(current_user)

    return {
        "success": True,
        "message": "Umesajiliwa kikamilifu kama mtoa huduma!",
        "user": {
            "id": str(current_user.id),
            "phone_number": current_user.phone,
            "name": current_user.name,
            "email": current_user.email,
            "photo_url": current_user.avatar_url,
            "role": current_user.role.value,
        }
    }


@router.post("/fcm-token")
def register_fcm_token(
    payload: dict,
    current_user: User = Depends(deps.get_current_user),
    db: Session = Depends(deps.get_db_session),
):
    """
    Register or update FCM token for push notifications.
    Called when app starts or when FCM token refreshes.
    """
    fcm_token = payload.get("fcm_token")
    if not fcm_token:
        raise HTTPException(status_code=400, detail="fcm_token is required")

    current_user.fcm_token = fcm_token
    db.commit()

    return {"success": True, "message": "FCM token registered"}
