import uuid
from datetime import datetime, timezone
from typing import Dict, Any, Optional, List
from sqlalchemy.orm import Session

from app.schemas.analysis import (
    AnalyzeUrlRequest,
    AnalysisResponse,
    MetricsData,
    SentimentBreakdown,
    ContentIntelligence,
    RecommendationItem,
    DataTransparency,
    KeywordItem,
    HashtagItem,
    PlatformStatus
)
from app.models.analysis import AnalysisRecord
from app.services.url_detector import detect_url
from app.providers.youtube import YouTubeProvider
from app.providers.instagram import InstagramProvider
from app.providers.x_api import XProvider
from app.services.sentiment_service import sentiment_service
from app.services.topic_service import topic_service
from app.services.recommendation_service import recommendation_engine
from app.services.llm_service import llm_service
from app.services.demo_data import DEMO_DATASETS
from app.config import settings

class AnalysisService:
    def __init__(self):
        self.youtube_provider = YouTubeProvider()
        self.instagram_provider = InstagramProvider()
        self.x_provider = XProvider()

    def get_platform_statuses(self) -> List[PlatformStatus]:
        return [
            PlatformStatus(
                platform="youtube",
                display_name="YouTube Data API v3",
                configured=self.youtube_provider.is_configured(),
                supported_content_types=["video", "short", "channel"],
                status_message="Configured with API Key" if self.youtube_provider.is_configured() else "Missing YOUTUBE_API_KEY in backend/.env",
                required_permissions="Public API Key (YouTube Data API v3 enabled in Google Cloud Console)"
            ),
            PlatformStatus(
                platform="instagram",
                display_name="Meta Instagram Graph API",
                configured=self.instagram_provider.is_configured(),
                supported_content_types=["post", "reel", "profile"],
                status_message="Configured with Access Token" if self.instagram_provider.is_configured() else "Missing INSTAGRAM_ACCESS_TOKEN in backend/.env",
                required_permissions="Meta Business Account OAuth ('instagram_basic', 'pages_show_list', 'instagram_manage_insights')"
            ),
            PlatformStatus(
                platform="x",
                display_name="X (Twitter) API v2",
                configured=self.x_provider.is_configured(),
                supported_content_types=["post", "profile"],
                status_message="Configured with Bearer Token" if self.x_provider.is_configured() else "Missing X_BEARER_TOKEN in backend/.env",
                required_permissions="X Developer App Bearer Token (v2 read endpoints)"
            )
        ]

    async def analyze_url(self, raw_url: str, db: Session) -> Dict[str, Any]:
        detection = detect_url(raw_url)
        if not detection.is_valid:
            return {
                "error": True,
                "status_code": 400,
                "detail": detection.error or "Invalid URL provided."
            }

        platform = detection.platform
        content_type = detection.content_type
        content_id = detection.content_id
        normalized_url = detection.normalized_url

        # Check for demo trigger URLs or demo query
        if "dQw4w9WgXcQ" in normalized_url or "demo" in raw_url.lower():
            if platform == "youtube" and "youtube_demo" in DEMO_DATASETS:
                demo_obj = DEMO_DATASETS["youtube_demo"].copy()
                demo_obj["id"] = str(uuid.uuid4())
                self._save_to_db(db, demo_obj)
                return demo_obj
            elif platform == "instagram" and "instagram_demo" in DEMO_DATASETS:
                demo_obj = DEMO_DATASETS["instagram_demo"].copy()
                demo_obj["id"] = str(uuid.uuid4())
                self._save_to_db(db, demo_obj)
                return demo_obj
            elif platform == "x" and "x_demo" in DEMO_DATASETS:
                demo_obj = DEMO_DATASETS["x_demo"].copy()
                demo_obj["id"] = str(uuid.uuid4())
                self._save_to_db(db, demo_obj)
                return demo_obj

        # Query live provider
        provider_data: Dict[str, Any] = {}
        if platform == "youtube":
            if content_type in ("video", "short"):
                provider_data = await self.youtube_provider.fetch_video_or_short(content_id)
            elif content_type == "channel":
                provider_data = await self.youtube_provider.fetch_channel(content_id)
        elif platform == "instagram":
            if content_type in ("post", "reel"):
                provider_data = await self.instagram_provider.fetch_media(content_id, content_type)
            elif content_type == "profile":
                provider_data = await self.instagram_provider.fetch_profile(content_id)
        elif platform == "x":
            if content_type == "post":
                provider_data = await self.x_provider.fetch_post(content_id)
            elif content_type == "profile":
                provider_data = await self.x_provider.fetch_profile(content_id)

        # Handle provider status when missing credentials or permissions
        if not provider_data.get("success", False):
            status = provider_data.get("status", "api_failure")
            msg = provider_data.get("message", "Unable to retrieve platform data.")
            
            # Create transparent diagnostic record. Do not fabricate fake statistics!
            record_id = str(uuid.uuid4())
            result = {
                "id": record_id,
                "submitted_url": raw_url,
                "normalized_url": normalized_url,
                "platform": platform,
                "content_type": content_type,
                "content_id": content_id,
                "title": f"{platform.capitalize()} {content_type.capitalize()} ({status.replace('_', ' ').capitalize()})",
                "creator": "Authorization Required" if status == "permission_required" else "Credentials Missing",
                "author_url": normalized_url,
                "published_at": None,
                "thumbnail_url": None,
                "permalink": normalized_url,
                "retrieval_status": status,
                "is_demo": False,
                "metrics": {
                    "views": None,
                    "likes": None,
                    "comments": None,
                    "shares": None,
                    "reposts": None,
                    "subscribers": None,
                    "video_count": None,
                    "engagement_rate": None,
                    "engagement_formula": "Unavailable due to missing API authorization.",
                    "duration_seconds": None
                },
                "sentiment": {
                    "positive": 0.0,
                    "neutral": 0.0,
                    "negative": 0.0,
                    "sample_size": 0,
                    "caption_sentiment": "unavailable",
                    "comments_sentiment": "unavailable",
                    "sampling_limitations": msg,
                    "themes": []
                },
                "content_intelligence": {
                    "keywords": [],
                    "hashtags": [],
                    "topics": [],
                    "caption_readability": {},
                    "hook_clarity": {},
                    "cta_presence": {},
                    "themes": []
                },
                "recommendations": [
                    {
                        "action": f"Connect your official {platform.capitalize()} API credentials in Settings.",
                        "evidence": msg,
                        "goal": "Authenticate with official platform API to unlock live statistics and audience analysis.",
                        "confidence": "high",
                        "limitations": "Live analysis requires authorized credentials per platform terms of service."
                    }
                ],
                "transparency": {
                    "data_source": f"Official {platform.capitalize()} API Verification",
                    "retrieved_fields": [],
                    "missing_fields": ["views", "likes", "comments", "caption", "comments"],
                    "authorization_status": f"Blocked: {msg}",
                    "timestamp": datetime.now(timezone.utc).isoformat(),
                    "processing_limitations": [msg]
                },
                "created_at": datetime.now(timezone.utc).isoformat()
            }
            self._save_to_db(db, result)
            return result

        # Provider Succeeded - Calculate Real Metrics & Run AI Analysis
        metrics_dict = provider_data.get("metrics", {})
        views = metrics_dict.get("views")
        likes = metrics_dict.get("likes")
        comments = metrics_dict.get("comments")
        shares = metrics_dict.get("shares")
        reposts = metrics_dict.get("reposts")

        # Engagement Rate calculation
        # Document every formula. If required denominator is unavailable, do NOT calculate a rate.
        engagement_rate = None
        engagement_formula = "Not calculable: Denominator (views/impressions) is not exposed by platform API."
        
        if views is not None and views > 0:
            interactions = (likes or 0) + (comments or 0) + (shares or reposts or 0)
            engagement_rate = round((interactions / views) * 100.0, 2)
            engagement_formula = f"({(likes or 0):,} likes + {(comments or 0):,} comments + {(shares or reposts or 0):,} shares) ÷ {views:,} views × 100"
        
        metrics_dict["engagement_rate"] = engagement_rate
        metrics_dict["engagement_formula"] = engagement_formula

        # Run AI Pipeline on retrieved text
        description_text = provider_data.get("description", "") or provider_data.get("title", "")
        retrieved_comments = provider_data.get("retrieved_comments", [])
        tags = provider_data.get("tags", [])

        sentiment_res = sentiment_service.analyze_dataset(description_text, retrieved_comments)
        content_intel = topic_service.analyze_content(description_text, tags)
        recs = recommendation_engine.generate_recommendations(
            platform=platform,
            content_type=content_type,
            metrics=metrics_dict,
            sentiment_data=sentiment_res,
            content_intel=content_intel
        )

        # Enhance with configured LLM if available
        try:
            llm_recs = await llm_service.generate_enhanced_insights(
                platform=platform,
                content_type=content_type,
                title=provider_data.get("title", ""),
                caption=description_text,
                metrics=metrics_dict,
                sentiment_data=sentiment_res,
                comments_sample=retrieved_comments
            )
            if llm_recs:
                recs = llm_recs
        except Exception:
            pass

        retrieved_fields = [k for k, v in metrics_dict.items() if v is not None]
        if description_text:
            retrieved_fields.append("caption_or_description")
        if retrieved_comments:
            retrieved_fields.append(f"comments_sample ({len(retrieved_comments)})")

        all_expected_fields = ["views", "likes", "comments", "shares", "reposts", "duration_seconds"]
        missing_fields = [f for f in all_expected_fields if metrics_dict.get(f) is None]

        transparency = {
            "data_source": f"Official {platform.capitalize()} Data API (Live Retrieval)",
            "retrieved_fields": retrieved_fields,
            "missing_fields": missing_fields,
            "authorization_status": "Authorized & Verified",
            "timestamp": datetime.now(timezone.utc).isoformat(),
            "processing_limitations": [
                f"Evaluated {len(retrieved_comments)} accessible public audience comments.",
                "Visual video frames and audio frequencies not parsed without multimodal render pass.",
                "Private follower analytics require creator account OAuth login."
            ]
        }

        record_id = str(uuid.uuid4())
        analysis_result = {
            "id": record_id,
            "submitted_url": raw_url,
            "normalized_url": normalized_url,
            "platform": platform,
            "content_type": content_type,
            "content_id": content_id,
            "title": provider_data.get("title"),
            "creator": provider_data.get("creator"),
            "author_url": provider_data.get("author_url") or normalized_url,
            "published_at": provider_data.get("published_at"),
            "thumbnail_url": provider_data.get("thumbnail_url"),
            "permalink": provider_data.get("permalink") or normalized_url,
            "retrieval_status": "live_success",
            "is_demo": False,
            "metrics": metrics_dict,
            "sentiment": sentiment_res,
            "content_intelligence": content_intel,
            "recommendations": recs,
            "transparency": transparency,
            "created_at": datetime.now(timezone.utc).isoformat(),
            "raw_data": provider_data.get("raw_data")
        }

        self._save_to_db(db, analysis_result)
        return analysis_result

    def _save_to_db(self, db: Session, result: Dict[str, Any]):
        try:
            record = AnalysisRecord(
                id=result["id"],
                submitted_url=result["submitted_url"],
                normalized_url=result["normalized_url"],
                platform=result["platform"],
                content_type=result["content_type"],
                content_id=result.get("content_id"),
                title=result.get("title"),
                creator=result.get("creator"),
                author_url=result.get("author_url"),
                published_at=result.get("published_at"),
                thumbnail_url=result.get("thumbnail_url"),
                permalink=result.get("permalink"),
                retrieval_status=result.get("retrieval_status", "live_success"),
                is_demo=result.get("is_demo", False),
                metrics=result.get("metrics"),
                sentiment=result.get("sentiment"),
                content_intelligence=result.get("content_intelligence"),
                recommendations=result.get("recommendations"),
                transparency=result.get("transparency"),
                raw_data=result.get("raw_data")
            )
            db.merge(record)
            db.commit()
        except Exception as e:
            db.rollback()

    def get_analysis_by_id(self, db: Session, analysis_id: str) -> Optional[Dict[str, Any]]:
        record = db.query(AnalysisRecord).filter(AnalysisRecord.id == analysis_id).first()
        if not record:
            # Check demo presets
            for demo in DEMO_DATASETS.values():
                if demo["id"] == analysis_id:
                    return demo
            return None

        return self._record_to_dict(record)

    def list_analyses(self, db: Session, limit: int = 50) -> List[Dict[str, Any]]:
        records = db.query(AnalysisRecord).order_by(AnalysisRecord.created_at.desc()).limit(limit).all()
        results = [self._record_to_dict(r) for r in records]
        
        # If DB is empty, provide demo samples so user immediately has context
        if not results:
            for d in DEMO_DATASETS.values():
                self._save_to_db(db, d)
            return list(DEMO_DATASETS.values())

        return results

    def delete_analysis(self, db: Session, analysis_id: str) -> bool:
        record = db.query(AnalysisRecord).filter(AnalysisRecord.id == analysis_id).first()
        if not record:
            return False
        db.delete(record)
        db.commit()
        return True

    def _record_to_dict(self, record: AnalysisRecord) -> Dict[str, Any]:
        return {
            "id": record.id,
            "submitted_url": record.submitted_url,
            "normalized_url": record.normalized_url,
            "platform": record.platform,
            "content_type": record.content_type,
            "content_id": record.content_id,
            "title": record.title,
            "creator": record.creator,
            "author_url": record.author_url,
            "published_at": record.published_at,
            "thumbnail_url": record.thumbnail_url,
            "permalink": record.permalink,
            "retrieval_status": record.retrieval_status,
            "is_demo": record.is_demo,
            "metrics": record.metrics or {},
            "sentiment": record.sentiment or {},
            "content_intelligence": record.content_intelligence or {},
            "recommendations": record.recommendations or [],
            "transparency": record.transparency or {},
            "created_at": record.created_at.isoformat() if record.created_at else datetime.now(timezone.utc).isoformat()
        }

analysis_service = AnalysisService()
