import re
import httpx
from typing import Dict, Any, Optional, List
from app.config import settings

class YouTubeProvider:
    def __init__(self, api_key: Optional[str] = None):
        self.api_key = api_key or settings.YOUTUBE_API_KEY
        self.base_url = "https://www.googleapis.com/youtube/v3"

    def is_configured(self) -> bool:
        return bool(self.api_key and len(self.api_key.strip()) > 5)

    def parse_iso8601_duration(self, duration_str: str) -> Optional[int]:
        """Convert ISO 8601 duration (e.g. PT15M33S, PT1M, PT45S) into total seconds."""
        if not duration_str:
            return None
        match = re.match(r'PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?', duration_str)
        if not match:
            return None
        hours = int(match.group(1) or 0)
        minutes = int(match.group(2) or 0)
        seconds = int(match.group(3) or 0)
        return hours * 3600 + minutes * 60 + seconds

    async def fetch_video_or_short(self, video_id: str) -> Dict[str, Any]:
        """Fetches video or short details and top public comments via YouTube Data API v3."""
        if not self.is_configured():
            return {
                "success": False,
                "status": "missing_credentials",
                "message": "YouTube API key is not configured. Add YOUTUBE_API_KEY in backend/.env to fetch live YouTube data."
            }

        async with httpx.AsyncClient(timeout=10.0) as client:
            # 1. Fetch video details
            video_url = f"{self.base_url}/videos"
            params = {
                "part": "snippet,statistics,contentDetails",
                "id": video_id,
                "key": self.api_key
            }
            res = await client.get(video_url, params=params)
            
            if res.status_code == 403:
                error_data = res.json().get("error", {})
                reason = error_data.get("message", "YouTube API quota exceeded or forbidden.")
                return {
                    "success": False,
                    "status": "api_failure",
                    "message": f"YouTube API 403 Forbidden: {reason}"
                }
            
            if res.status_code != 200:
                return {
                    "success": False,
                    "status": "api_failure",
                    "message": f"YouTube API returned status {res.status_code}: {res.text}"
                }

            data = res.json()
            items = data.get("items", [])
            if not items:
                return {
                    "success": False,
                    "status": "not_found",
                    "message": f"No YouTube video found with ID '{video_id}'. It may be private or deleted."
                }

            item = items[0]
            snippet = item.get("snippet", {})
            statistics = item.get("statistics", {})
            content_details = item.get("contentDetails", {})

            # Extract metrics cleanly. Do not invent missing values.
            views = int(statistics["viewCount"]) if "viewCount" in statistics else None
            likes = int(statistics["likeCount"]) if "likeCount" in statistics else None
            comments_count = int(statistics["commentCount"]) if "commentCount" in statistics else None

            duration_raw = content_details.get("duration", "")
            duration_seconds = self.parse_iso8601_duration(duration_raw)

            thumbnails = snippet.get("thumbnails", {})
            thumb_url = (
                thumbnails.get("maxres", {}).get("url") or
                thumbnails.get("high", {}).get("url") or
                thumbnails.get("medium", {}).get("url") or
                thumbnails.get("default", {}).get("url")
            )

            # 2. Fetch public comments if commentCount > 0
            comments: List[str] = []
            if comments_count and comments_count > 0:
                try:
                    comment_res = await client.get(
                        f"{self.base_url}/commentThreads",
                        params={
                            "part": "snippet",
                            "videoId": video_id,
                            "maxResults": 30,
                            "order": "relevance",
                            "key": self.api_key
                        }
                    )
                    if comment_res.status_code == 200:
                        comment_data = comment_res.json()
                        for c_item in comment_data.get("items", []):
                            top_comment = c_item.get("snippet", {}).get("topLevelComment", {}).get("snippet", {})
                            text = top_comment.get("textDisplay") or top_comment.get("textOriginal")
                            if text:
                                comments.append(text)
                except Exception:
                    # Non-fatal if comments fail or are disabled by creator
                    pass

            tags = snippet.get("tags", [])

            return {
                "success": True,
                "status": "live_success",
                "content_id": video_id,
                "title": snippet.get("title"),
                "description": snippet.get("description", ""),
                "creator": snippet.get("channelTitle"),
                "channel_id": snippet.get("channelId"),
                "published_at": snippet.get("publishedAt"),
                "thumbnail_url": thumb_url,
                "duration_seconds": duration_seconds,
                "tags": tags,
                "metrics": {
                    "views": views,
                    "likes": likes,
                    "comments": comments_count,
                    "shares": None, # YouTube Data API v3 does not publicly expose share counts
                    "duration_seconds": duration_seconds
                },
                "retrieved_comments": comments,
                "raw_data": {
                    "id": video_id,
                    "categoryId": snippet.get("categoryId"),
                    "tags": tags
                }
            }

    async def fetch_channel(self, channel_identifier: str) -> Dict[str, Any]:
        """Fetches channel information using channel ID, username, or @handle."""
        if not self.is_configured():
            return {
                "success": False,
                "status": "missing_credentials",
                "message": "YouTube API key is not configured. Add YOUTUBE_API_KEY in backend/.env to fetch live YouTube channel data."
            }

        async with httpx.AsyncClient(timeout=10.0) as client:
            params = {
                "part": "snippet,statistics,contentDetails",
                "key": self.api_key
            }

            if channel_identifier.startswith("@"):
                params["forHandle"] = channel_identifier.lstrip("@")
            elif channel_identifier.startswith("UC") and len(channel_identifier) == 24:
                params["id"] = channel_identifier
            else:
                params["forUsername"] = channel_identifier

            res = await client.get(f"{self.base_url}/channels", params=params)
            
            # If forUsername fails or handle not found, try search
            if res.status_code != 200 or not res.json().get("items"):
                if channel_identifier.startswith("@"):
                    # Retry with forUsername or search
                    search_res = await client.get(
                        f"{self.base_url}/search",
                        params={
                            "part": "snippet",
                            "q": channel_identifier,
                            "type": "channel",
                            "maxResults": 1,
                            "key": self.api_key
                        }
                    )
                    if search_res.status_code == 200 and search_res.json().get("items"):
                        c_id = search_res.json()["items"][0]["snippet"]["channelId"]
                        return await self.fetch_channel(c_id)

                return {
                    "success": False,
                    "status": "not_found",
                    "message": f"Channel '{channel_identifier}' not found or inaccessible."
                }

            item = res.json()["items"][0]
            snippet = item.get("snippet", {})
            statistics = item.get("statistics", {})

            subs = int(statistics["subscriberCount"]) if "subscriberCount" in statistics and not statistics.get("hiddenSubscriberCount") else None
            views = int(statistics["viewCount"]) if "viewCount" in statistics else None
            video_count = int(statistics["videoCount"]) if "videoCount" in statistics else None

            thumbnails = snippet.get("thumbnails", {})
            thumb_url = (
                thumbnails.get("high", {}).get("url") or
                thumbnails.get("medium", {}).get("url") or
                thumbnails.get("default", {}).get("url")
            )

            return {
                "success": True,
                "status": "live_success",
                "content_id": item.get("id"),
                "title": snippet.get("title"),
                "description": snippet.get("description", ""),
                "creator": snippet.get("title"),
                "channel_id": item.get("id"),
                "published_at": snippet.get("publishedAt"),
                "thumbnail_url": thumb_url,
                "metrics": {
                    "views": views,
                    "subscribers": subs,
                    "video_count": video_count,
                    "likes": None,
                    "comments": None
                },
                "retrieved_comments": [],
                "raw_data": {
                    "customUrl": snippet.get("customUrl"),
                    "country": snippet.get("country")
                }
            }
