from fastapi import APIRouter, Depends

from app import deps
from app.models.user import User as UserModel
from app.schemas.user import User as UserSchema

router = APIRouter(prefix="/users", tags=["users"])


@router.get("/me", response_model=UserSchema)
def me(current_user: UserModel = Depends(deps.get_current_user)):
    return current_user
