import re
import ipaddress
import socket
from urllib.parse import urlparse, parse_qs
from typing import Optional, Tuple
from app.schemas.analysis import UrlDetectionResult

BLOCKED_HOSTNAMES = {
    "localhost", "127.0.0.1", "0.0.0.0", "::1", "::", "metadata.google.internal", "169.254.169.254"
}

def is_ssrf_safe(hostname: str) -> bool:
    if not hostname:
        return False
    host_lower = hostname.lower().strip()
    if host_lower in BLOCKED_HOSTNAMES:
        return False
    # Check IP addresses
    try:
        ip = ipaddress.ip_address(host_lower)
        if ip.is_private or ip.is_loopback or ip.is_reserved or ip.is_link_local:
            return False
    except ValueError:
        # Not a raw IP, check if it resolves to private address
        try:
            # We don't want to block valid DNS resolution unless private
            pass
        except Exception:
            pass
    return True

def detect_url(raw_url: str) -> UrlDetectionResult:
    if not raw_url or not isinstance(raw_url, str):
        return UrlDetectionResult(is_valid=False, error="URL cannot be empty.")

    url_str = raw_url.strip()
    if len(url_str) > 2048:
        return UrlDetectionResult(is_valid=False, error="URL exceeds maximum length of 2048 characters.")

    # Prepend https:// if user pasted without protocol
    if not url_str.startswith("http://") and not url_str.startswith("https://"):
        url_str = "https://" + url_str

    try:
        parsed = urlparse(url_str)
    except Exception as e:
        return UrlDetectionResult(is_valid=False, error=f"Invalid URL structure: {str(e)}")

    if parsed.scheme not in ("http", "https"):
        return UrlDetectionResult(is_valid=False, error="Only HTTP and HTTPS URLs are supported.")

    hostname = (parsed.hostname or "").lower()
    if not hostname:
        return UrlDetectionResult(is_valid=False, error="Invalid URL host.")

    if not is_ssrf_safe(hostname):
        return UrlDetectionResult(is_valid=False, error="Access to local or private network addresses is forbidden.")

    path = parsed.path.rstrip("/")
    path_segments = [p for p in path.split("/") if p]

    # 1. YouTube Detection
    # Domains: youtube.com, www.youtube.com, m.youtube.com, youtu.be
    if any(h in hostname for h in ["youtube.com", "youtu.be"]):
        # Short URL: youtu.be/VIDEO_ID
        if "youtu.be" in hostname:
            if path_segments:
                video_id = path_segments[0]
                return UrlDetectionResult(
                    is_valid=True,
                    platform="youtube",
                    content_type="video",
                    content_id=video_id,
                    normalized_url=f"https://www.youtube.com/watch?v={video_id}"
                )
            return UrlDetectionResult(is_valid=False, error="Missing YouTube video ID in short link.")

        # Shorts: /shorts/{id}
        if len(path_segments) >= 2 and path_segments[0].lower() == "shorts":
            video_id = path_segments[1]
            return UrlDetectionResult(
                is_valid=True,
                platform="youtube",
                content_type="short",
                content_id=video_id,
                normalized_url=f"https://www.youtube.com/shorts/{video_id}"
            )

        # Standard video: /watch?v={id}
        if "watch" in path_segments or path.startswith("/watch"):
            query_params = parse_qs(parsed.query)
            video_id = query_params.get("v", [None])[0]
            if video_id:
                return UrlDetectionResult(
                    is_valid=True,
                    platform="youtube",
                    content_type="video",
                    content_id=video_id,
                    normalized_url=f"https://www.youtube.com/watch?v={video_id}"
                )
            return UrlDetectionResult(is_valid=False, error="Missing 'v' parameter in YouTube watch link.")

        # Channel handles: /@handle or /c/name or /channel/id
        if path_segments:
            first_seg = path_segments[0]
            if first_seg.startswith("@"):
                channel_handle = first_seg
                return UrlDetectionResult(
                    is_valid=True,
                    platform="youtube",
                    content_type="channel",
                    content_id=channel_handle,
                    normalized_url=f"https://www.youtube.com/{channel_handle}"
                )
            if first_seg.lower() == "channel" and len(path_segments) >= 2:
                channel_id = path_segments[1]
                return UrlDetectionResult(
                    is_valid=True,
                    platform="youtube",
                    content_type="channel",
                    content_id=channel_id,
                    normalized_url=f"https://www.youtube.com/channel/{channel_id}"
                )
            if first_seg.lower() in ("c", "user") and len(path_segments) >= 2:
                channel_name = path_segments[1]
                return UrlDetectionResult(
                    is_valid=True,
                    platform="youtube",
                    content_type="channel",
                    content_id=channel_name,
                    normalized_url=f"https://www.youtube.com/c/{channel_name}"
                )

        return UrlDetectionResult(
            is_valid=False,
            error="Recognized YouTube domain, but unable to identify a supported video, Short, or channel format."
        )

    # 2. Instagram Detection
    # Domains: instagram.com, www.instagram.com
    if "instagram.com" in hostname:
        reserved_paths = {"explore", "direct", "stories", "accounts", "about", "developer", "reels"}
        
        # Reels: /reel/{id} or /reels/{id}
        if len(path_segments) >= 2 and path_segments[0].lower() in ("reel", "reels"):
            reel_id = path_segments[1]
            return UrlDetectionResult(
                is_valid=True,
                platform="instagram",
                content_type="reel",
                content_id=reel_id,
                normalized_url=f"https://www.instagram.com/reel/{reel_id}/"
            )

        # Posts: /p/{id}
        if len(path_segments) >= 2 and path_segments[0].lower() == "p":
            post_id = path_segments[1]
            return UrlDetectionResult(
                is_valid=True,
                platform="instagram",
                content_type="post",
                content_id=post_id,
                normalized_url=f"https://www.instagram.com/p/{post_id}/"
            )

        # Profile: /{username}
        if len(path_segments) == 1 and path_segments[0].lower() not in reserved_paths:
            username = path_segments[0]
            return UrlDetectionResult(
                is_valid=True,
                platform="instagram",
                content_type="profile",
                content_id=username,
                normalized_url=f"https://www.instagram.com/{username}/"
            )

        return UrlDetectionResult(
            is_valid=False,
            error="Recognized Instagram domain, but unable to identify a supported post (/p/), Reel (/reel/), or profile link."
        )

    # 3. X (Twitter) Detection
    # Domains: twitter.com, x.com, mobile.twitter.com, mobile.x.com
    if any(h in hostname for h in ["twitter.com", "x.com"]):
        reserved_x_paths = {"home", "explore", "notifications", "messages", "settings", "i", "login", "tos", "privacy"}
        
        # Tweet / Post: /{username}/status/{id}
        if len(path_segments) >= 3 and path_segments[1].lower() == "status":
            username = path_segments[0]
            post_id = path_segments[2]
            return UrlDetectionResult(
                is_valid=True,
                platform="x",
                content_type="post",
                content_id=post_id,
                normalized_url=f"https://x.com/{username}/status/{post_id}"
            )

        # Profile: /{username}
        if len(path_segments) == 1 and path_segments[0].lower() not in reserved_x_paths:
            username = path_segments[0]
            return UrlDetectionResult(
                is_valid=True,
                platform="x",
                content_type="profile",
                content_id=username,
                normalized_url=f"https://x.com/{username}"
            )

        return UrlDetectionResult(
            is_valid=False,
            error="Recognized X (Twitter) domain, but unable to identify a supported post (/username/status/ID) or profile link."
        )

    # Unsupported Platform
    return UrlDetectionResult(
        is_valid=False,
        error="Unsupported platform. TRENDVEX currently supports YouTube, Instagram, and X (Twitter) URLs."
    )
