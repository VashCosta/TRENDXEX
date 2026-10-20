import io
import csv
from datetime import datetime, timezone
from typing import Dict, Any

class ReportService:
    def generate_csv(self, analysis: Dict[str, Any]) -> str:
        """Generates a comprehensive CSV string of the social media intelligence analysis."""
        output = io.StringIO()
        writer = csv.writer(output)

        writer.writerow(["TRENDVEX SOCIAL MEDIA INTELLIGENCE REPORT"])
        writer.writerow(["Generated At", datetime.now(timezone.utc).isoformat()])
        writer.writerow(["Platform", analysis.get("platform", "").upper()])
        writer.writerow(["Content Type", analysis.get("content_type", "")])
        writer.writerow(["Title / Excerpt", analysis.get("title", "")])
        writer.writerow(["Creator", analysis.get("creator", "")])
        writer.writerow(["URL", analysis.get("normalized_url", "")])
        writer.writerow(["Status", analysis.get("retrieval_status", "")])
        writer.writerow(["Is Demo Data", "YES (DEMO DATA — NOT LIVE)" if analysis.get("is_demo") else "NO (LIVE DATA)"])
        writer.writerow([])

        # Section 1: Performance Metrics
        writer.writerow(["--- PERFORMANCE METRICS ---"])
        writer.writerow(["Metric", "Value", "Notes / Definition"])
        metrics = analysis.get("metrics", {})
        
        def format_val(val):
            return "N/A (Not Disclosed by Platform)" if val is None else str(val)

        writer.writerow(["Views / Impressions", format_val(metrics.get("views")), "Total unique or playback impressions recorded by platform API."])
        writer.writerow(["Likes", format_val(metrics.get("likes")), "Audience positive reaction count."])
        writer.writerow(["Comments / Replies", format_val(metrics.get("comments")), "Direct textual audience feedback count."])
        writer.writerow(["Shares / Reposts", format_val(metrics.get("shares")), "Content amplification / retweet count."])
        writer.writerow(["Subscribers / Followers", format_val(metrics.get("subscribers")), "Profile follower baseline when analyzing profile."])
        
        eng_rate = metrics.get("engagement_rate")
        eng_str = f"{eng_rate}%" if eng_rate is not None else "N/A (Denominator unavailable)"
        writer.writerow(["Engagement Rate", eng_str, metrics.get("engagement_formula", "Calculated interaction percentage.")])
        writer.writerow([])

        # Section 2: Audience Sentiment
        writer.writerow(["--- AUDIENCE SENTIMENT & REACTION ---"])
        sentiment = analysis.get("sentiment", {})
        writer.writerow(["Positive Sentiment (%)", f"{sentiment.get('positive', 0)}%"])
        writer.writerow(["Neutral Sentiment (%)", f"{sentiment.get('neutral', 0)}%"])
        writer.writerow(["Negative Sentiment (%)", f"{sentiment.get('negative', 0)}%"])
        writer.writerow(["Sample Size", sentiment.get("sample_size", 0)])
        writer.writerow(["Creator Caption Tone", sentiment.get("caption_sentiment", "N/A")])
        writer.writerow(["Audience Tone", sentiment.get("comments_sentiment", "N/A")])
        writer.writerow(["Sampling Limitation", sentiment.get("sampling_limitations", "")])
        writer.writerow([])

        # Section 3: Content Intelligence
        writer.writerow(["--- CONTENT INTELLIGENCE ---"])
        content_intel = analysis.get("content_intelligence", {})
        readability = content_intel.get("caption_readability", {})
        hook = content_intel.get("hook_clarity", {})
        cta = content_intel.get("cta_presence", {})

        writer.writerow(["Reading Ease Score", readability.get("reading_ease_score", "N/A")])
        writer.writerow(["Reading Level", readability.get("reading_level", "N/A")])
        writer.writerow(["Hook Clarity", hook.get("clarity_rating", "N/A")])
        writer.writerow(["Call-to-Action Detected", "Yes" if cta.get("has_cta") else "No"])
        writer.writerow(["CTA Types", ", ".join(cta.get("detected_types", [])) if cta.get("detected_types") else "None"])
        writer.writerow([])

        # Section 4: AI Recommendations
        writer.writerow(["--- GROUNDED AI RECOMMENDATIONS ---"])
        writer.writerow(["#", "Recommended Action", "Supporting Evidence", "Target Goal", "Confidence", "Limitations"])
        recs = analysis.get("recommendations", [])
        for i, rec in enumerate(recs, 1):
            writer.writerow([
                i,
                rec.get("action", ""),
                rec.get("evidence", ""),
                rec.get("goal", ""),
                rec.get("confidence", "").upper(),
                rec.get("limitations", "")
            ])
        writer.writerow([])

        # Section 5: Data Transparency
        writer.writerow(["--- DATA TRANSPARENCY & AUDIT ---"])
        transparency = analysis.get("transparency", {})
        writer.writerow(["Data Source", transparency.get("data_source", "")])
        writer.writerow(["Retrieved Fields", ", ".join(transparency.get("retrieved_fields", []))])
        writer.writerow(["Missing Fields", ", ".join(transparency.get("missing_fields", []))])
        writer.writerow(["Authorization Status", transparency.get("authorization_status", "")])

        return output.getvalue()

    def generate_pdf(self, analysis: Dict[str, Any]) -> bytes:
        """Generates a professional PDF report using ReportLab."""
        try:
            from reportlab.lib.pagesizes import letter
            from reportlab.platypus import SimpleDocTemplate, Paragraph, Spacer, Table, TableStyle
            from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
            from reportlab.lib import colors

            buffer = io.BytesIO()
            doc = SimpleDocTemplate(
                buffer,
                pagesize=letter,
                rightMargin=36,
                leftMargin=36,
                topMargin=36,
                bottomMargin=36
            )

            styles = getSampleStyleSheet()
            
            # Custom Dark-themed Palette Styles
            title_style = ParagraphStyle(
                'TrendvexTitle',
                parent=styles['Heading1'],
                fontName='Helvetica-Bold',
                fontSize=20,
                textColor=colors.HexColor("#0f172a"),
                spaceAfter=6
            )
            h2_style = ParagraphStyle(
                'TrendvexH2',
                parent=styles['Heading2'],
                fontName='Helvetica-Bold',
                fontSize=13,
                textColor=colors.HexColor("#ef4444"),
                spaceBefore=12,
                spaceAfter=6
            )
            body_style = ParagraphStyle(
                'TrendvexBody',
                parent=styles['Normal'],
                fontName='Helvetica',
                fontSize=9,
                textColor=colors.HexColor("#334155"),
                leading=12
            )
            meta_style = ParagraphStyle(
                'TrendvexMeta',
                parent=styles['Italic'],
                fontName='Helvetica-Oblique',
                fontSize=8,
                textColor=colors.HexColor("#64748b")
            )

            elements = []

            # Header
            elements.append(Paragraph("TRENDVEX — Social Media Intelligence Report", title_style))
            elements.append(Paragraph("Decode the Trend. Dominate the Feed.", meta_style))
            if analysis.get("is_demo"):
                elements.append(Paragraph("<b>NOTICE: DEMO DATA — NOT LIVE</b>", ParagraphStyle('Warn', parent=body_style, textColor=colors.HexColor("#dc2626"))))
            elements.append(Spacer(1, 10))

            # Overview Card
            overview_data = [
                ["Platform:", analysis.get("platform", "").upper(), "Content Type:", analysis.get("content_type", "")],
                ["Creator / Channel:", analysis.get("creator", "Unknown"), "Retrieved Status:", analysis.get("retrieval_status", "")],
                ["Title / Excerpt:", Paragraph(analysis.get("title", "N/A"), body_style), "", ""]
            ]
            overview_table = Table(overview_data, colWidths=[100, 170, 100, 170])
            overview_table.setStyle(TableStyle([
                ('BACKGROUND', (0,0), (-1,-1), colors.HexColor("#f8fafc")),
                ('TEXTCOLOR', (0,0), (-1,-1), colors.HexColor("#0f172a")),
                ('FONTNAME', (0,0), (-1,-1), 'Helvetica-Bold'),
                ('FONTSIZE', (0,0), (-1,-1), 8),
                ('BOTTOMPADDING', (0,0), (-1,-1), 4),
                ('TOPPADDING', (0,0), (-1,-1), 4),
                ('GRID', (0,0), (-1,-1), 0.5, colors.HexColor("#cbd5e1"))
            ]))
            elements.append(overview_table)
            elements.append(Spacer(1, 10))

            # Metrics
            elements.append(Paragraph("1. Performance & Engagement Metrics", h2_style))
            metrics = analysis.get("metrics", {})
            def fmt(v):
                return "Not Disclosed" if v is None else f"{v:,}" if isinstance(v, int) else str(v)

            eng_val = f"{metrics.get('engagement_rate')}%" if metrics.get('engagement_rate') is not None else "N/A"
            metrics_data = [
                ["Views / Impressions", fmt(metrics.get("views")), "Likes", fmt(metrics.get("likes"))],
                ["Comments / Replies", fmt(metrics.get("comments")), "Shares / Reposts", fmt(metrics.get("shares"))],
                ["Engagement Rate", eng_val, "Formula Used", metrics.get("engagement_formula", "Standard")]
            ]
            metrics_table = Table(metrics_data, colWidths=[130, 140, 130, 140])
            metrics_table.setStyle(TableStyle([
                ('BACKGROUND', (0,0), (-1,-1), colors.HexColor("#ffffff")),
                ('FONTSIZE', (0,0), (-1,-1), 8),
                ('GRID', (0,0), (-1,-1), 0.5, colors.HexColor("#e2e8f0")),
                ('FONTNAME', (0,0), (0,-1), 'Helvetica-Bold'),
                ('FONTNAME', (2,0), (2,-1), 'Helvetica-Bold'),
            ]))
            elements.append(metrics_table)
            elements.append(Spacer(1, 10))

            # Audience Reactions & Sentiment
            elements.append(Paragraph("2. Audience Reaction & Sentiment Analysis", h2_style))
            sentiment = analysis.get("sentiment", {})
            sent_data = [
                ["Positive Affinity", f"{sentiment.get('positive', 0)}%", "Sample Size", str(sentiment.get("sample_size", 0))],
                ["Neutral Reaction", f"{sentiment.get('neutral', 0)}%", "Audience Tone", sentiment.get("comments_sentiment", "N/A")],
                ["Critical Feedback", f"{sentiment.get('negative', 0)}%", "Caption Tone", sentiment.get("caption_sentiment", "N/A")]
            ]
            sent_table = Table(sent_data, colWidths=[130, 140, 130, 140])
            sent_table.setStyle(TableStyle([
                ('BACKGROUND', (0,0), (-1,-1), colors.HexColor("#ffffff")),
                ('FONTSIZE', (0,0), (-1,-1), 8),
                ('GRID', (0,0), (-1,-1), 0.5, colors.HexColor("#e2e8f0")),
                ('FONTNAME', (0,0), (0,-1), 'Helvetica-Bold'),
                ('FONTNAME', (2,0), (2,-1), 'Helvetica-Bold'),
            ]))
            elements.append(sent_table)
            elements.append(Paragraph(f"<i>Limitation: {sentiment.get('sampling_limitations', '')}</i>", meta_style))
            elements.append(Spacer(1, 10))

            # Grounded Recommendations
            elements.append(Paragraph("3. Actionable AI Recommendations", h2_style))
            recs = analysis.get("recommendations", [])
            rec_rows = [["#", "Action & Supporting Evidence", "Objective / Goal", "Confidence"]]
            for i, r in enumerate(recs, 1):
                cell_text = f"<b>{r.get('action')}</b><br/><font color='#64748b'>Evidence: {r.get('evidence')}</font>"
                rec_rows.append([
                    str(i),
                    Paragraph(cell_text, body_style),
                    Paragraph(r.get('goal', ''), body_style),
                    r.get('confidence', '').upper()
                ])
            rec_table = Table(rec_rows, colWidths=[20, 290, 170, 60])
            rec_table.setStyle(TableStyle([
                ('BACKGROUND', (0,0), (-1,0), colors.HexColor("#f1f5f9")),
                ('GRID', (0,0), (-1,-1), 0.5, colors.HexColor("#cbd5e1")),
                ('FONTSIZE', (0,0), (-1,-1), 8),
                ('VALIGN', (0,0), (-1,-1), 'TOP'),
            ]))
            elements.append(rec_table)
            elements.append(Spacer(1, 10))

            # Transparency Notice
            elements.append(Paragraph("4. Data Transparency & System Disclosures", h2_style))
            trans = analysis.get("transparency", {})
            trans_text = (
                f"<b>Data Source:</b> {trans.get('data_source')}<br/>"
                f"<b>Retrieved Fields:</b> {', '.join(trans.get('retrieved_fields', []))}<br/>"
                f"<b>Missing Fields:</b> {', '.join(trans.get('missing_fields', []))}<br/>"
                f"<b>Notice:</b> TRENDVEX adheres to strict data transparency. Missing fields are never hallucinated or replaced with zeroes."
            )
            elements.append(Paragraph(trans_text, body_style))

            doc.build(elements)
            return buffer.getvalue()
        except Exception as e:
            # Fallback to plain text bytes if ReportLab encounters any font or layout exception
            return f"TRENDVEX REPORT GENERATION ERROR: {str(e)}\n\n{self.generate_csv(analysis)}".encode('utf-8')

report_service = ReportService()
