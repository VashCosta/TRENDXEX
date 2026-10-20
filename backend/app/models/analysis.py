import uuid
from datetime import datetime, timezone
from sqlalchemy import Column, String, Boolean, DateTime, JSON, Text
from app.database.connection import Base

class AnalysisRecord(Base):
    __tablename__ = "analyses"

    id = Column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    submitted_url = Column(Text, nullable=False)
    normalized_url = Column(Text, nullable=False)
    platform = Column(String(50), nullable=False)
    content_type = Column(String(50), nullable=False)
    content_id = Column(String(100), nullable=True)
    title = Column(Text, nullable=True)
    creator = Column(String(200), nullable=True)
    author_url = Column(Text, nullable=True)
    published_at = Column(String(100), nullable=True)
    thumbnail_url = Column(Text, nullable=True)
    permalink = Column(Text, nullable=True)
    retrieval_status = Column(String(50), nullable=False, default="live_success")
    is_demo = Column(Boolean, default=False, nullable=False)

    metrics = Column(JSON, nullable=True, default=dict)
    sentiment = Column(JSON, nullable=True, default=dict)
    content_intelligence = Column(JSON, nullable=True, default=dict)
    recommendations = Column(JSON, nullable=True, default=list)
    transparency = Column(JSON, nullable=True, default=dict)
    raw_data = Column(JSON, nullable=True, default=dict)

    created_at = Column(DateTime, default=lambda: datetime.now(timezone.utc), nullable=False)
