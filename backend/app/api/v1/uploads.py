from uuid import uuid4

from fastapi import APIRouter, Depends

from app import deps
from app.schemas.common import MessageResponse
from app.schemas.user import User as UserSchema

router = APIRouter(prefix="/uploads", tags=["uploads"])


@router.post("/presign", response_model=MessageResponse)
def presign(_: UserSchema = Depends(deps.get_current_user)):
    fake_url = f"https://minio.local/{uuid4()}"
    return MessageResponse(message=fake_url)
