from pydantic import BaseModel


class CategoryCreate(BaseModel):
    slug: str
    name_en: str
    name_sw: str
    icon: str | None = None


class Category(CategoryCreate):
    id: int

    class Config:
        from_attributes = True
