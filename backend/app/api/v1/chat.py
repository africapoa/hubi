from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy.orm import Session

from app import deps
from app.models.job import ChatMessage, Job
from app.models.user import User
from app.schemas.job import ChatMessage as ChatMessageSchema
from app.schemas.job import ChatMessageCreate

router = APIRouter(prefix="/chat", tags=["chat"])


@router.get("/{job_id}", response_model=list[ChatMessageSchema])
def fetch_messages(
    job_id: int,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    job = db.query(Job).filter(Job.id == job_id).first()
    if not job:
        raise HTTPException(status_code=404, detail="Job not found")

    if current_user.id not in {job.customer_id, job.provider_id}:
        raise HTTPException(status_code=403, detail="Not a participant")

    return (
        db.query(ChatMessage)
        .filter(ChatMessage.job_id == job_id)
        .order_by(ChatMessage.created_at.asc())
        .all()
    )


@router.post("/", response_model=ChatMessageSchema, status_code=201)
def send_message(
    payload: ChatMessageCreate,
    db: Session = Depends(deps.get_db_session),
    current_user: User = Depends(deps.get_current_user),
):
    job = db.query(Job).filter(Job.id == payload.job_id).first()
    if not job:
        raise HTTPException(status_code=404, detail="Job not found")

    if current_user.id not in {job.customer_id, job.provider_id}:
        raise HTTPException(status_code=403, detail="Not a participant")

    message = ChatMessage(
        job_id=payload.job_id,
        sender_user_id=current_user.id,
        body=payload.body,
        media_url=payload.media_url,
    )
    db.add(message)
    db.commit()
    db.refresh(message)
    return message
