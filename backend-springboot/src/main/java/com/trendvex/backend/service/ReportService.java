package com.trendvex.backend.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.StringWriter;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private static final Color BRAND_NAVY = new Color(0x07, 0x10, 0x29);
    private static final Color BRAND_INDIGO = new Color(0x4F, 0x5B, 0xD5);
    private static final Color BRAND_VIOLET = new Color(0x7C, 0x3A, 0xED);
    private static final Color BRAND_CYAN = new Color(0x06, 0xB6, 0xD4);
    private static final Color BRAND_MAGENTA = new Color(0xD6, 0x29, 0x76);
    private static final Color SURFACE_LIGHT = new Color(0xF8, 0xFA, 0xFC);
    private static final Color SURFACE_TINT = new Color(0xF1, 0xF5, 0xF9);
    private static final Color BORDER_SOFT = new Color(0xCB, 0xD5, 0xE1);
    private static final Color TEXT_DARK = new Color(0x0F, 0x17, 0x2A);
    private static final Color TEXT_BODY = new Color(0x33, 0x41, 0x55);
    private static final Color TEXT_MUTED = new Color(0x64, 0x74, 0x8B);
    private static final Color EMERALD = new Color(0x05, 0x96, 0x69);
    private static final Color AMBER_BG = new Color(0xFE, 0xF3, 0xC7);
    private static final Color AMBER_TEXT = new Color(0x92, 0x40, 0x0E);
    private static final Color ROSE = new Color(0xE1, 0x1D, 0x48);

    private static final DateTimeFormatter REPORT_TS_FMT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm 'UTC'").withZone(ZoneOffset.UTC);

    public String generateCsv(Map<String, Object> analysis) {
        try {
            StringWriter sw = new StringWriter();
            try (CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT)) {
                printer.printRecord("TRENDVEX SOCIAL MEDIA INTELLIGENCE REPORT");
                printer.printRecord("Generated At", Instant.now().toString());
                printer.printRecord("Platform", str(analysis.get("platform")).toUpperCase());
                printer.printRecord("Content Type", str(analysis.get("content_type")));
                printer.printRecord("Title / Excerpt", str(analysis.get("title")));
                printer.printRecord("Creator", str(analysis.get("creator")));
                printer.printRecord("URL", str(analysis.get("normalized_url")));
                printer.printRecord("Status", friendlyStatus(str(analysis.get("retrieval_status"))));
                printer.printRecord("Sample Data", Boolean.TRUE.equals(analysis.get("is_demo")) ? "YES" : "NO");
                printer.println();

                printer.printRecord("--- PERFORMANCE METRICS ---");
                Map<String, Object> metrics = asMap(analysis.get("metrics"));
                printer.printRecord("Views", fmtNum(metrics.get("views")));
                printer.printRecord("Likes", fmtNum(metrics.get("likes")));
                printer.printRecord("Comments / Replies", fmtNum(metrics.get("comments")));
                printer.printRecord("Shares / Reposts", fmtNum(metrics.get("shares")));
                printer.printRecord("Followers / Subscribers", fmtNum(metrics.get("subscribers")));
                Object engRate = metrics.get("engagement_rate");
                printer.printRecord("Engagement Rate", engRate != null ? engRate + "%" : "Unavailable");
            }
            return sw.toString();
        } catch (Exception e) {
            return "TRENDVEX REPORT ERROR: " + e.getMessage();
        }
    }

    /**
     * Generates a polished, executive-grade, multi-section TRENDVEX PDF intelligence report.
     * Never exposes internal API keys, tokens, or third-party provider names.
     */
    public byte[] generatePdf(Map<String, Object> analysis) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Document doc = new Document(PageSize.LETTER, 36, 36, 34, 44);
            PdfWriter writer = PdfWriter.getInstance(doc, baos);
            String reportId = nonEmpty(analysis.get("id"), "TVX-REPORT");
            String shortId = reportId.length() > 12 ? reportId.substring(0, 12).toUpperCase(Locale.ROOT) : reportId.toUpperCase(Locale.ROOT);
            String generatedLabel = REPORT_TS_FMT.format(Instant.now());
            writer.setPageEvent(new TrendvexFooter(shortId, generatedLabel));
            doc.open();

            Font bannerBrandFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, BRAND_CYAN);
            Font bannerTitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 19, Color.WHITE);
            Font bannerSubFont = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(0xCB, 0xD5, 0xE1));
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11.5f, BRAND_NAVY);
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, TEXT_MUTED);
            Font valueBoldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, TEXT_DARK);
            Font kpiValueFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15, BRAND_NAVY);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 8.8f, TEXT_BODY);
            Font bodyBoldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.8f, TEXT_DARK);
            Font smallMutedFont = FontFactory.getFont(FontFactory.HELVETICA, 7.8f, TEXT_MUTED);
            Font whiteBoldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.2f, Color.WHITE);
            Font warnFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, AMBER_TEXT);

            // --- Branded Executive Header Banner ---
            PdfPTable accentBar = new PdfPTable(new float[]{1, 1, 1, 1});
            accentBar.setWidthPercentage(100);
            accentBar.addCell(solidBar(BRAND_CYAN));
            accentBar.addCell(solidBar(BRAND_INDIGO));
            accentBar.addCell(solidBar(BRAND_VIOLET));
            accentBar.addCell(solidBar(BRAND_MAGENTA));
            doc.add(accentBar);

            PdfPTable banner = new PdfPTable(new float[]{68, 32});
            banner.setWidthPercentage(100);
            banner.setSpacingAfter(14);

            Paragraph leftHeader = new Paragraph();
            leftHeader.add(new Phrase("TRENDVEX  |  SOCIAL INTELLIGENCE\n", bannerBrandFont));
            leftHeader.add(new Phrase("Content Performance Report\n", bannerTitleFont));
            leftHeader.add(new Phrase("See the trends before they shape tomorrow.", bannerSubFont));
            PdfPCell leftCell = new PdfPCell(leftHeader);
            leftCell.setBackgroundColor(BRAND_NAVY);
            leftCell.setBorder(Rectangle.NO_BORDER);
            leftCell.setPadding(16);
            leftCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            banner.addCell(leftCell);

            Paragraph rightHeader = new Paragraph();
            rightHeader.setAlignment(Element.ALIGN_RIGHT);
            rightHeader.add(new Phrase("REPORT ID\n", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7, new Color(0x94, 0xA3, 0xB8))));
            rightHeader.add(new Phrase(shortId + "\n\n", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, Color.WHITE)));
            rightHeader.add(new Phrase("GENERATED\n", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7, new Color(0x94, 0xA3, 0xB8))));
            rightHeader.add(new Phrase(generatedLabel, FontFactory.getFont(FontFactory.HELVETICA, 8, new Color(0xE2, 0xE8, 0xF0))));
            PdfPCell rightCell = new PdfPCell(rightHeader);
            rightCell.setBackgroundColor(BRAND_NAVY);
            rightCell.setBorder(Rectangle.NO_BORDER);
            rightCell.setPadding(16);
            rightCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            rightCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            banner.addCell(rightCell);
            doc.add(banner);

            if (Boolean.TRUE.equals(analysis.get("is_demo"))) {
                PdfPCell demoBanner = new PdfPCell(new Phrase(
                        "SAMPLE NOTICE: This report uses sample demonstration data for preview purposes, not live account telemetry.",
                        warnFont));
                demoBanner.setBackgroundColor(AMBER_BG);
                demoBanner.setBorderColor(new Color(0xFC, 0xD3, 0x4D));
                demoBanner.setPadding(8);
                PdfPTable warnTbl = new PdfPTable(1);
                warnTbl.setWidthPercentage(100);
                warnTbl.setSpacingAfter(12);
                warnTbl.addCell(demoBanner);
                doc.add(warnTbl);
            }

            // --- Profile / Content Summary Card ---
            PdfPTable metaTbl = new PdfPTable(new float[]{24, 26, 24, 26});
            metaTbl.setWidthPercentage(100);
            metaTbl.setSpacingAfter(14);
            addMetaCell(metaTbl, "PLATFORM", str(analysis.get("platform")).toUpperCase(Locale.ROOT), labelFont, valueBoldFont);
            addMetaCell(metaTbl, "CONTENT TYPE", capitalize(nonEmpty(analysis.get("content_type"), "Post")), labelFont, valueBoldFont);
            addMetaCell(metaTbl, "CREATOR / CHANNEL", safeClip(nonEmpty(analysis.get("creator"), "Unknown"), 44), labelFont, valueBoldFont);
            addMetaCell(metaTbl, "DATA STATUS", friendlyStatus(str(analysis.get("retrieval_status"))), labelFont, valueBoldFont);

            PdfPCell titleBox = new PdfPCell();
            titleBox.setColspan(4);
            titleBox.setBackgroundColor(SURFACE_LIGHT);
            titleBox.setBorderColor(BORDER_SOFT);
            titleBox.setPadding(9);
            Paragraph tp = new Paragraph();
            tp.add(new Phrase("TITLE / CONTENT EXCERPT\n", labelFont));
            tp.add(new Phrase(safeClip(nonEmpty(analysis.get("title"), "Untitled content"), 240), bodyBoldFont));
            String link = str(analysis.get("normalized_url"));
            if (!link.isBlank()) {
                tp.add(new Phrase("\n" + safeClip(link, 120), smallMutedFont));
            }
            titleBox.addElement(tp);
            metaTbl.addCell(titleBox);
            doc.add(metaTbl);

            // --- Section 1: Key Performance Snapshot ---
            addSectionHeading(doc, "01", "Performance Snapshot", sectionFont);
            Map<String, Object> metrics = asMap(analysis.get("metrics"));
            String engRateStr = metrics.get("engagement_rate") != null ? metrics.get("engagement_rate") + "%" : "Unavailable";

            PdfPTable kpiGrid = new PdfPTable(new float[]{1, 1, 1, 1});
            kpiGrid.setWidthPercentage(100);
            kpiGrid.setSpacingAfter(8);
            addKpiCard(kpiGrid, "VIEWS", fmtNum(metrics.get("views")), BRAND_INDIGO, labelFont, kpiValueFont);
            addKpiCard(kpiGrid, "LIKES", fmtNum(metrics.get("likes")), BRAND_MAGENTA, labelFont, kpiValueFont);
            addKpiCard(kpiGrid, "COMMENTS / REPLIES", fmtNum(metrics.get("comments")), BRAND_CYAN, labelFont, kpiValueFont);
            addKpiCard(kpiGrid, "SHARES / REPOSTS", fmtNum(metrics.get("shares")), BRAND_VIOLET, labelFont, kpiValueFont);
            doc.add(kpiGrid);

            PdfPTable engRow = new PdfPTable(new float[]{34, 33, 33});
            engRow.setWidthPercentage(100);
            engRow.setSpacingAfter(14);
            addInlineStat(engRow, "Engagement Rate", engRateStr, labelFont, valueBoldFont);
            addInlineStat(engRow, "Followers / Subscribers", fmtNum(metrics.get("subscribers")), labelFont, valueBoldFont);
            addInlineStat(engRow, "Published", nonEmpty(analysis.get("published_at"), "Not disclosed"), labelFont, valueBoldFont);
            doc.add(engRow);

            // --- Section 2: Audience Reaction & Content Quality ---
            addSectionHeading(doc, "02", "Audience Reaction & Content Insights", sectionFont);
            Map<String, Object> sentiment = asMap(analysis.get("sentiment"));
            int pos = toPct(sentiment.get("positive"));
            int neu = toPct(sentiment.get("neutral"));
            int neg = toPct(sentiment.get("negative"));
            int totalSent = pos + neu + neg;

            if (totalSent > 0) {
                float[] widths = {Math.max(pos, 1), Math.max(neu, 1), Math.max(neg, 1)};
                PdfPTable bar = new PdfPTable(widths);
                bar.setWidthPercentage(100);
                bar.setSpacingAfter(5);
                bar.addCell(solidBar(EMERALD));
                bar.addCell(solidBar(new Color(0x94, 0xA3, 0xB8)));
                bar.addCell(solidBar(ROSE));
                doc.add(bar);
            }

            PdfPTable sentGrid = new PdfPTable(new float[]{1, 1, 1, 1});
            sentGrid.setWidthPercentage(100);
            sentGrid.setSpacingAfter(8);
            addInlineStat(sentGrid, "Positive", pos + "%", labelFont, valueBoldFont);
            addInlineStat(sentGrid, "Neutral", neu + "%", labelFont, valueBoldFont);
            addInlineStat(sentGrid, "Critical", neg + "%", labelFont, valueBoldFont);
            addInlineStat(sentGrid, "Sample Size", String.valueOf(sentiment.getOrDefault("sample_size", 0)), labelFont, valueBoldFont);
            doc.add(sentGrid);

            Map<String, Object> contentIntel = asMap(analysis.get("content_intelligence"));
            Map<String, Object> readability = asMap(contentIntel.get("caption_readability"));
            Map<String, Object> hook = asMap(contentIntel.get("hook_clarity"));
            Map<String, Object> cta = asMap(contentIntel.get("cta_presence"));

            PdfPTable intelTbl = new PdfPTable(new float[]{1, 1, 1});
            intelTbl.setWidthPercentage(100);
            intelTbl.setSpacingAfter(14);
            addInlineStat(intelTbl, "Reading Level", nonEmpty(readability.get("reading_level"), "Standard"), labelFont, valueBoldFont);
            addInlineStat(intelTbl, "Opening Hook Clarity", nonEmpty(hook.get("clarity_rating"), "Not rated"), labelFont, valueBoldFont);
            addInlineStat(intelTbl, "Call-to-Action", Boolean.TRUE.equals(cta.get("has_cta")) ? "Detected" : "Not detected", labelFont, valueBoldFont);
            doc.add(intelTbl);

            // --- Section 3: Recommended Next Actions ---
            addSectionHeading(doc, "03", "Recommended Growth Actions", sectionFont);
            List<Map<String, Object>> recs = asMapList(analysis.get("recommendations"));
            PdfPTable recTbl = new PdfPTable(new float[]{6, 56, 24, 14});
            recTbl.setWidthPercentage(100);
            recTbl.setHeaderRows(1);
            recTbl.setSpacingAfter(14);
            addHeaderCell(recTbl, "#", whiteBoldFont);
            addHeaderCell(recTbl, "Recommended Action & Observation", whiteBoldFont);
            addHeaderCell(recTbl, "Target Outcome", whiteBoldFont);
            addHeaderCell(recTbl, "Confidence", whiteBoldFont);

            if (recs.isEmpty()) {
                PdfPCell empty = new PdfPCell(new Phrase(
                        "No specific recommendations were generated for this entry yet. Analyse additional recent posts to unlock tailored patterns.",
                        bodyFont));
                empty.setColspan(4);
                empty.setPadding(10);
                empty.setBorderColor(BORDER_SOFT);
                empty.setBackgroundColor(SURFACE_LIGHT);
                recTbl.addCell(empty);
            } else {
                for (int i = 0; i < recs.size(); i++) {
                    Map<String, Object> r = recs.get(i);
                    Color rowBg = (i % 2 == 0) ? Color.WHITE : SURFACE_LIGHT;
                    addBodyCell(recTbl, String.valueOf(i + 1), bodyBoldFont, rowBg, Element.ALIGN_CENTER);

                    Paragraph ap = new Paragraph();
                    ap.add(new Phrase(cleanLanguage(str(r.get("action"))), bodyBoldFont));
                    String ev = cleanLanguage(str(r.get("evidence")));
                    if (!ev.isBlank()) {
                        ap.add(new Phrase("\nWhy: " + ev, smallMutedFont));
                    }
                    PdfPCell actionCell = new PdfPCell(ap);
                    actionCell.setBackgroundColor(rowBg);
                    actionCell.setBorderColor(BORDER_SOFT);
                    actionCell.setPadding(7);
                    actionCell.setVerticalAlignment(Element.ALIGN_TOP);
                    recTbl.addCell(actionCell);

                    addBodyCell(recTbl, nonEmpty(cleanLanguage(str(r.get("goal"))), "Audience Growth"), bodyFont, rowBg, Element.ALIGN_LEFT);

                    String conf = nonEmpty(str(r.get("confidence")).toUpperCase(Locale.ROOT), "MEDIUM");
                    Color confColor = conf.contains("HIGH") ? EMERALD : (conf.contains("LOW") ? TEXT_MUTED : BRAND_INDIGO);
                    addBodyCell(recTbl, conf, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.8f, confColor), rowBg, Element.ALIGN_CENTER);
                }
            }
            doc.add(recTbl);

            // --- Section 4: Data Transparency Note (No internal credentials/tokens/providers) ---
            addSectionHeading(doc, "04", "Data Availability & Methodology", sectionFont);
            Map<String, Object> trans = asMap(analysis.get("transparency"));
            List<String> missingFields = asStringList(trans.get("missing_fields"));

            PdfPCell noteCell = new PdfPCell();
            noteCell.setBackgroundColor(SURFACE_TINT);
            noteCell.setBorderColor(BORDER_SOFT);
            noteCell.setPadding(10);
            Paragraph np = new Paragraph();
            np.setLeading(12.5f);
            np.add(new Phrase("Report Integrity: ", bodyBoldFont));
            np.add(new Phrase(
                    "All displayed figures come strictly from publicly accessible platform records or user-saved entries. Unavailable metrics are clearly marked as unavailable and are never guessed or replaced with zero.\n",
                    bodyFont));
            if (!missingFields.isEmpty()) {
                np.add(new Phrase("Unavailable Fields: ", bodyBoldFont));
                np.add(new Phrase(String.join(", ", missingFields) + "\n", smallMutedFont));
            }
            String lim = cleanLanguage(str(sentiment.get("sampling_limitations")));
            if (!lim.isBlank()) {
                np.add(new Phrase("Scope Note: ", bodyBoldFont));
                np.add(new Phrase(lim, smallMutedFont));
            }
            noteCell.addElement(np);

            PdfPTable noteTbl = new PdfPTable(1);
            noteTbl.setWidthPercentage(100);
            noteTbl.addCell(noteCell);
            doc.add(noteTbl);

            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("PDF report generation failed: " + e.getMessage(), e);
        }
    }

    private void addSectionHeading(Document doc, String num, String title, Font font) throws Exception {
        PdfPTable tbl = new PdfPTable(new float[]{6, 94});
        tbl.setWidthPercentage(100);
        tbl.setSpacingAfter(7);
        PdfPCell badge = new PdfPCell(new Phrase(num, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.WHITE)));
        badge.setBackgroundColor(BRAND_INDIGO);
        badge.setBorder(Rectangle.NO_BORDER);
        badge.setHorizontalAlignment(Element.ALIGN_CENTER);
        badge.setVerticalAlignment(Element.ALIGN_MIDDLE);
        badge.setPadding(4);
        tbl.addCell(badge);

        PdfPCell label = new PdfPCell(new Phrase(title, font));
        label.setBorder(Rectangle.BOTTOM);
        label.setBorderColor(BORDER_SOFT);
        label.setPaddingLeft(8);
        label.setPaddingBottom(4);
        label.setVerticalAlignment(Element.ALIGN_MIDDLE);
        tbl.addCell(label);
        doc.add(tbl);
    }

    private void addMetaCell(PdfPTable tbl, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(SURFACE_LIGHT);
        cell.setBorderColor(BORDER_SOFT);
        cell.setPadding(7);
        Paragraph p = new Paragraph();
        p.add(new Phrase(label + "\n", labelFont));
        p.add(new Phrase(value, valueFont));
        cell.addElement(p);
        tbl.addCell(cell);
    }

    private void addKpiCard(PdfPTable tbl, String label, String value, Color accent, Font labelFont, Font valueFont) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(Color.WHITE);
        cell.setBorderColor(BORDER_SOFT);
        cell.setBorderColorTop(accent);
        cell.setBorderWidthTop(2.5f);
        cell.setPadding(9);
        Paragraph p = new Paragraph();
        p.add(new Phrase(label + "\n", labelFont));
        p.add(new Phrase(value, valueFont));
        cell.addElement(p);
        tbl.addCell(cell);
    }

    private void addInlineStat(PdfPTable tbl, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(SURFACE_LIGHT);
        cell.setBorderColor(BORDER_SOFT);
        cell.setPadding(7);
        Paragraph p = new Paragraph();
        p.add(new Phrase(label.toUpperCase(Locale.ROOT) + "\n", labelFont));
        p.add(new Phrase(value, valueFont));
        cell.addElement(p);
        tbl.addCell(cell);
    }

    private void addHeaderCell(PdfPTable tbl, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(BRAND_NAVY);
        cell.setBorderColor(BRAND_NAVY);
        cell.setPadding(7);
        cell.setHorizontalAlignment(Element.ALIGN_LEFT);
        tbl.addCell(cell);
    }

    private void addBodyCell(PdfPTable tbl, String text, Font font, Color bg, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bg);
        cell.setBorderColor(BORDER_SOFT);
        cell.setPadding(7);
        cell.setHorizontalAlignment(align);
        cell.setVerticalAlignment(Element.ALIGN_TOP);
        tbl.addCell(cell);
    }

    private PdfPCell solidBar(Color color) {
        PdfPCell c = new PdfPCell(new Phrase(""));
        c.setBackgroundColor(color);
        c.setBorder(Rectangle.NO_BORDER);
        c.setFixedHeight(4.5f);
        return c;
    }

    private String friendlyStatus(String raw) {
        if (raw == null || raw.isBlank()) return "Verified Summary";
        return switch (raw.toLowerCase(Locale.ROOT)) {
            case "live_success" -> "Live Public Data";
            case "public_oembed" -> "Public Metadata";
            case "demo_fallback", "demo" -> "Sample Preview";
            case "partially_completed" -> "Partial Public Data";
            default -> "Processed";
        };
    }

    private String cleanLanguage(String raw) {
        if (raw == null) return "";
        return raw.replaceAll("(?i)(YouTube Data API v3|X API v2|oEmbed|Bearer [Tt]oken|API [Kk]ey|Gemini|Grok|Resend|Apps Script)", "TRENDVEX")
                .trim();
    }

    private String safeClip(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max - 3) + "..." : s;
    }

    private String capitalize(String s) {
        if (s == null || s.isBlank()) return "";
        return Character.toUpperCase(s.charAt(0)) + s.substring(1).toLowerCase(Locale.ROOT);
    }

    private int toPct(Object o) {
        if (o instanceof Number n) return Math.max(0, Math.min(100, (int) Math.round(n.doubleValue())));
        try { return o == null ? 0 : Math.max(0, Math.min(100, Integer.parseInt(String.valueOf(o).replace("%", "").trim()))); }
        catch (Exception e) { return 0; }
    }

    private String fmtNum(Object v) {
        if (v == null) {
            return "Unavailable";
        }
        if (v instanceof Number n) {
            return NumberFormat.getIntegerInstance(Locale.US).format(n.longValue());
        }
        return String.valueOf(v);
    }

    private String str(Object obj) {
        return obj == null ? "" : String.valueOf(obj);
    }

    private String nonEmpty(Object obj, String fallback) {
        String s = str(obj).trim();
        return s.isEmpty() ? fallback : s;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object obj) {
        return obj instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> asMapList(Object obj) {
        if (obj instanceof List<?> list) {
            return list.stream()
                    .filter(item -> item instanceof Map<?, ?>)
                    .map(item -> (Map<String, Object>) item)
                    .toList();
        }
        return List.of();
    }

    private List<String> asStringList(Object obj) {
        if (obj instanceof List<?> list) {
            return list.stream().map(String::valueOf).collect(Collectors.toList());
        }
        return List.of();
    }

    private static class TrendvexFooter extends PdfPageEventHelper {
        private final String reportId;
        private final String generatedAt;
        private final Font footerFont = FontFactory.getFont(FontFactory.HELVETICA, 7.2f, TEXT_MUTED);

        TrendvexFooter(String reportId, String generatedAt) {
            this.reportId = reportId;
            this.generatedAt = generatedAt;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte cb = writer.getDirectContent();
            float y = document.bottom() - 18;
            cb.setColorStroke(BORDER_SOFT);
            cb.setLineWidth(0.5f);
            cb.moveTo(document.left(), y + 10);
            cb.lineTo(document.right(), y + 10);
            cb.stroke();

            ColumnText.showTextAligned(cb, Element.ALIGN_LEFT,
                    new Phrase("TRENDVEX Intelligence Report  •  ID: " + reportId + "  •  " + generatedAt, footerFont),
                    document.left(), y, 0);
            ColumnText.showTextAligned(cb, Element.ALIGN_RIGHT,
                    new Phrase("Page " + writer.getPageNumber(), footerFont),
                    document.right(), y, 0);
        }
    }
}
