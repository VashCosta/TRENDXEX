import pytest
from app.services.url_detector import detect_url

def test_detect_youtube_video():
    url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
    res = detect_url(url)
    assert res.is_valid is True
    assert res.platform == "youtube"
    assert res.content_type == "video"
    assert res.content_id == "dQw4w9WgXcQ"
    assert res.normalized_url == "https://www.youtube.com/watch?v=dQw4w9WgXcQ"

def test_detect_youtube_short():
    url = "https://www.youtube.com/shorts/abc123XYZ"
    res = detect_url(url)
    assert res.is_valid is True
    assert res.platform == "youtube"
    assert res.content_type == "short"
    assert res.content_id == "abc123XYZ"

def test_detect_youtube_short_link():
    url = "https://youtu.be/dQw4w9WgXcQ"
    res = detect_url(url)
    assert res.is_valid is True
    assert res.platform == "youtube"
    assert res.content_type == "video"
    assert res.content_id == "dQw4w9WgXcQ"

def test_detect_youtube_channel():
    url = "https://www.youtube.com/@mkbhd"
    res = detect_url(url)
    assert res.is_valid is True
    assert res.platform == "youtube"
    assert res.content_type == "channel"
    assert res.content_id == "@mkbhd"

def test_detect_instagram_post():
    url = "https://www.instagram.com/p/C-123456789/"
    res = detect_url(url)
    assert res.is_valid is True
    assert res.platform == "instagram"
    assert res.content_type == "post"
    assert res.content_id == "C-123456789"

def test_detect_instagram_reel():
    url = "https://www.instagram.com/reel/REEL_ID_999/"
    res = detect_url(url)
    assert res.is_valid is True
    assert res.platform == "instagram"
    assert res.content_type == "reel"
    assert res.content_id == "REEL_ID_999"

def test_detect_instagram_profile():
    url = "https://www.instagram.com/natgeo"
    res = detect_url(url)
    assert res.is_valid is True
    assert res.platform == "instagram"
    assert res.content_type == "profile"
    assert res.content_id == "natgeo"

def test_detect_x_post():
    url = "https://x.com/elonmusk/status/1234567890123456789"
    res = detect_url(url)
    assert res.is_valid is True
    assert res.platform == "x"
    assert res.content_type == "post"
    assert res.content_id == "1234567890123456789"

def test_detect_twitter_post():
    url = "https://twitter.com/OpenAI/status/987654321"
    res = detect_url(url)
    assert res.is_valid is True
    assert res.platform == "x"
    assert res.content_type == "post"
    assert res.content_id == "987654321"

def test_detect_ssrf_blocking():
    res = detect_url("http://localhost:8080/exploit")
    assert res.is_valid is False
    assert "forbidden" in (res.error or "").lower()

    res2 = detect_url("http://127.0.0.1/admin")
    assert res2.is_valid is False

def test_unsupported_platform():
    res = detect_url("https://www.tiktok.com/@user/video/1234")
    assert res.is_valid is False
    assert "unsupported" in (res.error or "").lower()
