import os
from typing import Optional
from dotenv import load_dotenv

load_dotenv()

class Settings:
    HOST: str = os.getenv("HOST", "127.0.0.1")
    PORT: int = int(os.getenv("PORT", "8000"))
    DEBUG: bool = os.getenv("DEBUG", "true").lower() in ("true", "1", "yes")

    # Database
    DATABASE_URL: str = os.getenv("DATABASE_URL", "sqlite:///./trendvex.db")

    # Social Media Platforms
    YOUTUBE_API_KEY: Optional[str] = os.getenv("YOUTUBE_API_KEY", "").strip() or None
    
    INSTAGRAM_ACCESS_TOKEN: Optional[str] = os.getenv("INSTAGRAM_ACCESS_TOKEN", "").strip() or None
    INSTAGRAM_BUSINESS_ACCOUNT_ID: Optional[str] = os.getenv("INSTAGRAM_BUSINESS_ACCOUNT_ID", "").strip() or None
    
    X_BEARER_TOKEN: Optional[str] = os.getenv("X_BEARER_TOKEN", "").strip() or None
    X_API_KEY: Optional[str] = os.getenv("X_API_KEY", "").strip() or None
    X_API_SECRET: Optional[str] = os.getenv("X_API_SECRET", "").strip() or None

    # AI Integration
    AI_PROVIDER: str = os.getenv("AI_PROVIDER", "local").lower()
    OPENAI_API_KEY: Optional[str] = os.getenv("OPENAI_API_KEY", "").strip() or None
    GEMINI_API_KEY: Optional[str] = os.getenv("GEMINI_API_KEY", "").strip() or None

settings = Settings()
