import httpx
from typing import Dict, Any, Optional
from app.config import settings

class InstagramProvider:
    def __init__(self, access_token: Optional[str] = None, business_account_id: Optional[str] = None):
        self.access_token = access_token or settings.INSTAGRAM_ACCESS_TOKEN
        self.business_account_id = business_account_id or settings.INSTAGRAM_BUSINESS_ACCOUNT_ID
        self.graph_base_url = "https://graph.facebook.com/v20.0"

    def is_configured(self) -> bool:
        return bool(self.access_token and len(self.access_token.strip()) > 10)

    async def fetch_media(self, media_shortcode_or_id: str, content_type: str) -> Dict[str, Any]:
        """
        Retrieves Instagram media data through official Meta Instagram Graph API.
        Meta's official Graph API allows reading media from connected Professional/Business accounts.
        Arbitrary unauthenticated public scraping is disallowed by Meta terms of service.
        """
        if not self.is_configured():
            return {
                "success": False,
                "status": "missing_credentials",
                "message": (
                    "Instagram Graph API credentials are not configured. To analyze Instagram content, "
                    "configure INSTAGRAM_ACCESS_TOKEN and INSTAGRAM_BUSINESS_ACCOUNT_ID in backend/.env. "
                    "Meta requires 'instagram_basic' and 'pages_show_list' permissions."
                )
            }

        async with httpx.AsyncClient(timeout=10.0) as client:
            # First, check if media matches an item from the connected account's media feed
            if self.business_account_id:
                try:
                    feed_url = f"{self.graph_base_url}/{self.business_account_id}/media"
                    params = {
                        "fields": "id,caption,media_type,media_product_type,like_count,comments_count,permalink,timestamp,thumbnail_url,media_url",
                        "access_token": self.access_token,
                        "limit": 50
                    }
                    res = await client.get(feed_url, params=params)
                    if res.status_code == 200:
                        feed_items = res.json().get("data", [])
                        matched_item = None
                        for item in feed_items:
                            # Match shortcode or id against permalink or id
                            if media_shortcode_or_id in item.get("permalink", "") or item.get("id") == media_shortcode_or_id:
                                matched_item = item
                                break

                        if matched_item:
                            return self._format_instagram_media(matched_item, content_type)
                except Exception:
                    pass

            # Try direct media query if media_id is a numeric Graph API ID
            try:
                media_url = f"{self.graph_base_url}/{media_shortcode_or_id}"
                params = {
                    "fields": "id,caption,media_type,like_count,comments_count,permalink,timestamp,thumbnail_url,media_url",
                    "access_token": self.access_token
                }
                res = await client.get(media_url, params=params)
                if res.status_code == 200:
                    return self._format_instagram_media(res.json(), content_type)
            except Exception:
                pass

            return {
                "success": False,
                "status": "permission_required",
                "message": (
                    f"Content '{media_shortcode_or_id}' was not found within your authorized Instagram Business Account media feed. "
                    "Meta Instagram Graph API policies require that third-party apps only analyze content from authorized accounts "
                    "or with explicit user access grants."
                )
            }

    async def fetch_profile(self, username: str) -> Dict[str, Any]:
        """Fetches authorized Instagram Business / Creator profile details via Graph API."""
        if not self.is_configured():
            return {
                "success": False,
                "status": "missing_credentials",
                "message": (
                    f"Instagram profile analysis for '@{username}' requires official Meta Instagram Graph API connection. "
                    "Set INSTAGRAM_ACCESS_TOKEN in backend/.env with 'instagram_basic' permission."
                )
            }

        async with httpx.AsyncClient(timeout=10.0) as client:
            if self.business_account_id:
                try:
                    url = f"{self.graph_base_url}/{self.business_account_id}"
                    params = {
                        "fields": "id,username,name,biography,followers_count,follows_count,media_count,profile_picture_url,website",
                        "access_token": self.access_token
                    }
                    res = await client.get(url, params=params)
                    if res.status_code == 200:
                        data = res.json()
                        # If username matches or is authorized account
                        if data.get("username", "").lower() == username.lower() or not username:
                            return {
                                "success": True,
                                "status": "live_success",
                                "content_id": data.get("id"),
                                "title": f"@{data.get('username')}",
                                "description": data.get("biography", ""),
                                "creator": data.get("name") or data.get("username"),
                                "published_at": None,
                                "thumbnail_url": data.get("profile_picture_url"),
                                "metrics": {
                                    "subscribers": data.get("followers_count"),
                                    "video_count": data.get("media_count"),
                                    "views": None,
                                    "likes": None,
                                    "comments": None
                                },
                                "retrieved_comments": [],
                                "raw_data": data
                            }
                except Exception:
                    pass

            return {
                "success": False,
                "status": "permission_required",
                "message": (
                    f"Profile '@{username}' is not the currently linked Meta Business Account. "
                    "Under Meta's Platform Policy, querying other accounts requires Instagram Business Discovery permission."
                )
            }

    def _format_instagram_media(self, item: Dict[str, Any], content_type: str) -> Dict[str, Any]:
        caption = item.get("caption", "")
        likes = item.get("like_count")
        comments = item.get("comments_count")

        return {
            "success": True,
            "status": "live_success",
            "content_id": item.get("id"),
            "title": caption[:80] + ("..." if len(caption) > 80 else "") if caption else f"Instagram {content_type.capitalize()}",
            "description": caption,
            "creator": "Authorized Instagram Account",
            "published_at": item.get("timestamp"),
            "thumbnail_url": item.get("thumbnail_url") or item.get("media_url"),
            "permalink": item.get("permalink"),
            "metrics": {
                "likes": likes,
                "comments": comments,
                "views": None, # Video views are accessible via insights endpoint for videos
                "shares": None
            },
            "retrieved_comments": [],
            "raw_data": item
        }
