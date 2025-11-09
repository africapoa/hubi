from fastapi import APIRouter, Depends
from sqlalchemy.orm import Session

from app import deps
from app.models.catalog import ServiceCategory
from app.schemas.category import Category, CategoryCreate

router = APIRouter(prefix="/categories", tags=["categories"])


@router.get("/", response_model=list[Category])
def list_categories(db: Session = Depends(deps.get_db_session)):
    return db.query(ServiceCategory).order_by(ServiceCategory.name_en).all()


@router.post("/", response_model=Category, status_code=201)
def create_category(payload: CategoryCreate, db: Session = Depends(deps.get_db_session)):
    category = ServiceCategory(**payload.dict())
    db.add(category)
    db.commit()
    db.refresh(category)
    return category
