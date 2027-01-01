package com.trendvex.backend;

import com.trendvex.backend.dto.UrlDetectionResult;
import com.trendvex.backend.service.UrlDetectorService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UrlDetectorServiceTest {

    private final UrlDetectorService detector = new UrlDetectorService();

    @Test
    void testDetectYoutubeVideo() {
        UrlDetectionResult res = detector.detectUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ");
        assertTrue(res.isValid());
        assertEquals("youtube", res.getPlatform());
        assertEquals("video", res.getContentType());
        assertEquals("dQw4w9WgXcQ", res.getContentId());
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", res.getNormalizedUrl());
    }

    @Test
    void testDetectYoutubeShort() {
        UrlDetectionResult res = detector.detectUrl("https://www.youtube.com/shorts/abc123XYZ");
        assertTrue(res.isValid());
        assertEquals("youtube", res.getPlatform());
        assertEquals("short", res.getContentType());
        assertEquals("abc123XYZ", res.getContentId());
    }

    @Test
    void testDetectYoutubeShortLink() {
        UrlDetectionResult res = detector.detectUrl("https://youtu.be/dQw4w9WgXcQ");
        assertTrue(res.isValid());
        assertEquals("youtube", res.getPlatform());
        assertEquals("video", res.getContentType());
        assertEquals("dQw4w9WgXcQ", res.getContentId());
    }

    @Test
    void testDetectYoutubeChannel() {
        UrlDetectionResult res = detector.detectUrl("https://www.youtube.com/@mkbhd");
        assertTrue(res.isValid());
        assertEquals("youtube", res.getPlatform());
        assertEquals("channel", res.getContentType());
        assertEquals("@mkbhd", res.getContentId());
    }

    @Test
    void testDetectInstagramPost() {
        UrlDetectionResult res = detector.detectUrl("https://www.instagram.com/p/C-123456789/");
        assertTrue(res.isValid());
        assertEquals("instagram", res.getPlatform());
        assertEquals("post", res.getContentType());
        assertEquals("C-123456789", res.getContentId());
    }

    @Test
    void testDetectInstagramReel() {
        UrlDetectionResult res = detector.detectUrl("https://www.instagram.com/reel/REEL_ID_999/");
        assertTrue(res.isValid());
        assertEquals("instagram", res.getPlatform());
        assertEquals("reel", res.getContentType());
        assertEquals("REEL_ID_999", res.getContentId());
    }

    @Test
    void testDetectInstagramProfile() {
        UrlDetectionResult res = detector.detectUrl("https://www.instagram.com/natgeo");
        assertTrue(res.isValid());
        assertEquals("instagram", res.getPlatform());
        assertEquals("profile", res.getContentType());
        assertEquals("natgeo", res.getContentId());
    }

    @Test
    void testDetectXPost() {
        UrlDetectionResult res = detector.detectUrl("https://x.com/elonmusk/status/1234567890123456789");
        assertTrue(res.isValid());
        assertEquals("x", res.getPlatform());
        assertEquals("post", res.getContentType());
        assertEquals("1234567890123456789", res.getContentId());
    }

    @Test
    void testDetectTwitterPost() {
        UrlDetectionResult res = detector.detectUrl("https://twitter.com/OpenAI/status/987654321");
        assertTrue(res.isValid());
        assertEquals("x", res.getPlatform());
        assertEquals("post", res.getContentType());
        assertEquals("987654321", res.getContentId());
    }

    @Test
    void testDetectSsrfBlocking() {
        UrlDetectionResult res = detector.detectUrl("http://localhost:8080/exploit");
        assertFalse(res.isValid());
        assertNotNull(res.getError());
        assertTrue(res.getError().toLowerCase().contains("forbidden"));

        UrlDetectionResult res2 = detector.detectUrl("http://127.0.0.1/admin");
        assertFalse(res2.isValid());
    }

    @Test
    void testUnsupportedPlatform() {
        UrlDetectionResult res = detector.detectUrl("https://www.tiktok.com/@user/video/1234");
        assertFalse(res.isValid());
        assertNotNull(res.getError());
        assertTrue(res.getError().toLowerCase().contains("unsupported"));
    }
}
