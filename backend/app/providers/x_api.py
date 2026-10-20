import httpx
from typing import Dict, Any, Optional
from app.config import settings

class XProvider:
    def __init__(self, bearer_token: Optional[str] = None):
        self.bearer_token = bearer_token or settings.X_BEARER_TOKEN
        self.base_url = "https://api.twitter.com/2"

    def is_configured(self) -> bool:
        return bool(self.bearer_token and len(self.bearer_token.strip()) > 10)

    async def fetch_post(self, post_id: str) -> Dict[str, Any]:
        """Fetches post details and public engagement metrics via official X API v2."""
        if not self.is_configured():
            return {
                "success": False,
                "status": "missing_credentials",
                "message": "X (Twitter) Bearer Token is not configured. Add X_BEARER_TOKEN in backend/.env to query live posts."
            }

        headers = {
            "Authorization": f"Bearer {self.bearer_token}"
        }
        params = {
            "tweet.fields": "public_metrics,created_at,text,author_id,entities",
            "expansions": "author_id",
            "user.fields": "name,username,profile_image_url,verified"
        }

        async with httpx.AsyncClient(timeout=10.0) as client:
            res = await client.get(f"{self.base_url}/tweets/{post_id}", headers=headers, params=params)

            if res.status_code == 429:
                return {
                    "success": False,
                    "status": "rate_limited",
                    "message": "X API rate limit reached. Official Free/Basic tier rate limits are active. Please retry shortly."
                }

            if res.status_code == 401 or res.status_code == 403:
                return {
                    "success": False,
                    "status": "permission_required",
                    "message": f"X API returned {res.status_code} Unauthorized/Forbidden. Verify your Bearer token and developer access tier."
                }

            if res.status_code != 200:
                return {
                    "success": False,
                    "status": "api_failure",
                    "message": f"X API error ({res.status_code}): {res.text}"
                }

            data = res.json()
            tweet_data = data.get("data")
            if not tweet_data:
                return {
                    "success": False,
                    "status": "not_found",
                    "message": f"Post ID '{post_id}' was not found on X or may be deleted/private."
                }

            # Extract author
            author_info = {}
            includes = data.get("includes", {})
            users = includes.get("users", [])
            if users:
                author_info = users[0]

            creator_name = author_info.get("name") or author_info.get("username") or "X User"
            username = author_info.get("username", "")

            metrics_raw = tweet_data.get("public_metrics", {})
            likes = metrics_raw.get("like_count")
            replies = metrics_raw.get("reply_count")
            reposts = metrics_raw.get("retweet_count")
            quotes = metrics_raw.get("quote_count", 0)
            views = metrics_raw.get("impression_count")

            total_reposts = (reposts or 0) + (quotes or 0) if (reposts is not None or quotes is not None) else None

            text = tweet_data.get("text", "")

            return {
                "success": True,
                "status": "live_success",
                "content_id": post_id,
                "title": text[:80] + ("..." if len(text) > 80 else ""),
                "description": text,
                "creator": f"{creator_name} (@{username})" if username else creator_name,
                "author_url": f"https://x.com/{username}" if username else None,
                "published_at": tweet_data.get("created_at"),
                "thumbnail_url": author_info.get("profile_image_url"),
                "metrics": {
                    "views": views,
                    "likes": likes,
                    "comments": replies,
                    "shares": total_reposts,
                    "reposts": total_reposts
                },
                "retrieved_comments": [],
                "raw_data": tweet_data
            }

    async def fetch_profile(self, username: str) -> Dict[str, Any]:
        """Fetches public user profile information via official X API v2."""
        if not self.is_configured():
            return {
                "success": False,
                "status": "missing_credentials",
                "message": f"X Bearer Token is required to analyze @{username}. Configure X_BEARER_TOKEN in backend/.env."
            }

        headers = {
            "Authorization": f"Bearer {self.bearer_token}"
        }
        params = {
            "user.fields": "public_metrics,description,profile_image_url,created_at,verified"
        }

        async with httpx.AsyncClient(timeout=10.0) as client:
            res = await client.get(f"{self.base_url}/users/by/username/{username}", headers=headers, params=params)

            if res.status_code == 429:
                return {
                    "success": False,
                    "status": "rate_limited",
                    "message": "X API rate limit reached on user lookup."
                }

            if res.status_code != 200:
                return {
                    "success": False,
                    "status": "api_failure",
                    "message": f"X API error ({res.status_code}): {res.text}"
                }

            data = res.json().get("data")
            if not data:
                return {
                    "success": False,
                    "status": "not_found",
                    "message": f"User '@{username}' not found on X."
                }

            metrics_raw = data.get("public_metrics", {})
            followers = metrics_raw.get("followers_count")
            following = metrics_raw.get("following_count")
            tweet_count = metrics_raw.get("tweet_count")

            return {
                "success": True,
                "status": "live_success",
                "content_id": data.get("id"),
                "title": f"@{data.get('username')}",
                "description": data.get("description", ""),
                "creator": f"{data.get('name')} (@{data.get('username')})",
                "author_url": f"https://x.com/{data.get('username')}",
                "published_at": data.get("created_at"),
                "thumbnail_url": data.get("profile_image_url"),
                "metrics": {
                    "subscribers": followers,
                    "video_count": tweet_count,
                    "views": None,
                    "likes": None,
                    "comments": None
                },
                "retrieved_comments": [],
                "raw_data": data
            }
