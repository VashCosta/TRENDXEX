from fastapi import APIRouter, Depends, HTTPException, Query, Response
from sqlalchemy.orm import Session
from typing import List, Dict, Any, Optional

from app.database.connection import get_db
from app.schemas.analysis import (
    AnalyzeUrlRequest,
    AnalysisResponse,
    PlatformStatus,
    UrlDetectionResult
)
from app.services.analysis_service import analysis_service
from app.services.url_detector import detect_url
from app.services.report_service import report_service

router = APIRouter(prefix="/api")

@router.get("/health")
def health_check():
    return {
        "status": "healthy",
        "service": "TRENDVEX Backend API",
        "version": "1.0.0"
    }

@router.get("/platforms", response_model=List[PlatformStatus])
def get_platforms():
    return analysis_service.get_platform_statuses()

@router.post("/detect-url", response_model=UrlDetectionResult)
def detect_url_endpoint(payload: AnalyzeUrlRequest):
    return detect_url(payload.url)

@router.post("/analyze-url")
async def analyze_url_endpoint(payload: AnalyzeUrlRequest, db: Session = Depends(get_db)):
    result = await analysis_service.analyze_url(payload.url, db)
    if result.get("error"):
        raise HTTPException(status_code=result.get("status_code", 400), detail=result.get("detail"))
    return result

@router.get("/analyses")
def list_analyses(limit: int = Query(50, ge=1, le=100), db: Session = Depends(get_db)):
    return analysis_service.list_analyses(db, limit)

@router.get("/analyses/{analysis_id}")
def get_analysis(analysis_id: str, db: Session = Depends(get_db)):
    record = analysis_service.get_analysis_by_id(db, analysis_id)
    if not record:
        raise HTTPException(status_code=404, detail="Analysis record not found.")
    return record

@router.get("/analyses/{analysis_id}/report")
def export_report(
    analysis_id: str,
    format: str = Query("csv", pattern="^(csv|pdf)$"),
    db: Session = Depends(get_db)
):
    record = analysis_service.get_analysis_by_id(db, analysis_id)
    if not record:
        raise HTTPException(status_code=404, detail="Analysis record not found.")

    clean_title = (record.get("content_id") or "report").replace("/", "_")

    if format == "csv":
        csv_content = report_service.generate_csv(record)
        return Response(
            content=csv_content,
            media_type="text/csv",
            headers={
                "Content-Disposition": f'attachment; filename="trendvex_{record.get("platform")}_{clean_title}.csv"'
            }
        )
    else:
        pdf_bytes = report_service.generate_pdf(record)
        return Response(
            content=pdf_bytes,
            media_type="application/pdf",
            headers={
                "Content-Disposition": f'attachment; filename="trendvex_{record.get("platform")}_{clean_title}.pdf"'
            }
        )

@router.delete("/analyses/{analysis_id}")
def delete_analysis(analysis_id: str, db: Session = Depends(get_db)):
    success = analysis_service.delete_analysis(db, analysis_id)
    if not success:
        raise HTTPException(status_code=404, detail="Analysis record not found or already deleted.")
    return {"success": True, "deleted_id": analysis_id}
