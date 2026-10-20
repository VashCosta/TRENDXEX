from typing import List, Optional, Dict, Any
from pydantic import BaseModel, Field

class AnalyzeUrlRequest(BaseModel):
    url: str = Field(..., description="The social media URL to analyze")

class UrlDetectionResult(BaseModel):
    is_valid: bool
    platform: Optional[str] = None
    content_type: Optional[str] = None
    content_id: Optional[str] = None
    normalized_url: Optional[str] = None
    error: Optional[str] = None

class RecommendationItem(BaseModel):
    action: str
    evidence: str
    goal: str
    confidence: str # 'high' | 'medium' | 'low'
    limitations: Optional[str] = None

class MetricsData(BaseModel):
    views: Optional[int] = None
    likes: Optional[int] = None
    comments: Optional[int] = None
    shares: Optional[int] = None
    reposts: Optional[int] = None
    subscribers: Optional[int] = None
    video_count: Optional[int] = None
    engagement_rate: Optional[float] = None
    engagement_formula: Optional[str] = None
    duration_seconds: Optional[int] = None
    extra: Optional[Dict[str, Any]] = None

class SentimentBreakdown(BaseModel):
    positive: float = 0.0
    neutral: float = 0.0
    negative: float = 0.0
    sample_size: int = 0
    caption_sentiment: Optional[str] = None
    comments_sentiment: Optional[str] = None
    sampling_limitations: str = ""
    themes: List[str] = []

class KeywordItem(BaseModel):
    word: str
    count: int

class HashtagItem(BaseModel):
    tag: str
    count: int

class ContentIntelligence(BaseModel):
    keywords: List[KeywordItem] = []
    hashtags: List[HashtagItem] = []
    topics: List[str] = []
    caption_readability: Dict[str, Any] = {}
    hook_clarity: Dict[str, Any] = {}
    cta_presence: Dict[str, Any] = {}
    themes: List[str] = []

class DataTransparency(BaseModel):
    data_source: str
    retrieved_fields: List[str] = []
    missing_fields: List[str] = []
    authorization_status: str
    timestamp: str
    processing_limitations: List[str] = []

class AnalysisResponse(BaseModel):
    id: str
    submitted_url: str
    normalized_url: str
    platform: str
    content_type: str
    content_id: Optional[str] = None
    title: Optional[str] = None
    creator: Optional[str] = None
    author_url: Optional[str] = None
    published_at: Optional[str] = None
    thumbnail_url: Optional[str] = None
    permalink: Optional[str] = None
    retrieval_status: str
    is_demo: bool = False
    metrics: MetricsData
    sentiment: SentimentBreakdown
    content_intelligence: ContentIntelligence
    recommendations: List[RecommendationItem] = []
    transparency: DataTransparency
    created_at: str

class PlatformStatus(BaseModel):
    platform: str
    display_name: str
    configured: bool
    supported_content_types: List[str]
    status_message: str
    required_permissions: str
