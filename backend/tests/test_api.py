import pytest
from fastapi.testclient import TestClient
from app.main import app

client = TestClient(app)

def test_health():
    res = client.get("/api/health")
    assert res.status_code == 200
    assert res.json()["status"] == "healthy"

def test_platforms():
    res = client.get("/api/platforms")
    assert res.status_code == 200
    platforms = res.json()
    assert len(platforms) == 3
    platform_names = [p["platform"] for p in platforms]
    assert "youtube" in platform_names
    assert "instagram" in platform_names
    assert "x" in platform_names

def test_detect_url_api():
    res = client.post("/api/detect-url", json={"url": "https://www.youtube.com/watch?v=dQw4w9WgXcQ"})
    assert res.status_code == 200
    data = res.json()
    assert data["is_valid"] is True
    assert data["platform"] == "youtube"
    assert data["content_type"] == "video"

def test_detect_invalid_url_api():
    res = client.post("/api/detect-url", json={"url": "https://invalid-non-social.com/video"})
    assert res.status_code == 200
    data = res.json()
    assert data["is_valid"] is False

def test_analyze_demo_youtube_url():
    res = client.post("/api/analyze-url", json={"url": "https://www.youtube.com/watch?v=dQw4w9WgXcQ"})
    assert res.status_code == 200
    data = res.json()
    assert data["platform"] == "youtube"
    assert data["content_type"] == "video"
    assert data["is_demo"] is True
    assert data["metrics"]["views"] == 482500
    assert len(data["recommendations"]) >= 3
    assert data["transparency"]["data_source"] is not None

def test_list_analyses_and_export():
    # 1. Trigger an analysis to ensure at least one exists
    post_res = client.post("/api/analyze-url", json={"url": "https://www.youtube.com/watch?v=dQw4w9WgXcQ"})
    analysis_id = post_res.json()["id"]

    # 2. List analyses
    list_res = client.get("/api/analyses")
    assert list_res.status_code == 200
    analyses = list_res.json()
    assert len(analyses) >= 1

    # 3. Get analysis by ID
    get_res = client.get(f"/api/analyses/{analysis_id}")
    assert get_res.status_code == 200
    assert get_res.json()["id"] == analysis_id

    # 4. Export CSV
    csv_res = client.get(f"/api/analyses/{analysis_id}/report?format=csv")
    assert csv_res.status_code == 200
    assert "text/csv" in csv_res.headers["content-type"]
    assert "TRENDVEX SOCIAL MEDIA INTELLIGENCE REPORT" in csv_res.text

    # 5. Export PDF
    pdf_res = client.get(f"/api/analyses/{analysis_id}/report?format=pdf")
    assert pdf_res.status_code == 200
    assert "application/pdf" in pdf_res.headers["content-type"]
    assert len(pdf_res.content) > 100
