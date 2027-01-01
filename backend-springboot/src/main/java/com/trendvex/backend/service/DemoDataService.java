package com.trendvex.backend.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class DemoDataService {

    private static final String DEMO_JSON = """
    {
      "youtube_demo": {
        "id": "demo-yt-001",
        "submitted_url": "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
        "normalized_url": "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
        "platform": "youtube",
        "content_type": "video",
        "content_id": "dQw4w9WgXcQ",
        "title": "Building Production AI Agents from Scratch in 2026",
        "creator": "Synthetix Engineering",
        "author_url": "https://www.youtube.com/@synthetix_eng",
        "published_at": "2026-09-15T14:30:00Z",
        "thumbnail_url": "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?w=800&auto=format&fit=crop&q=80",
        "permalink": "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
        "retrieval_status": "demo",
        "is_demo": true,
        "metrics": {
          "views": 482500,
          "likes": 29400,
          "comments": 1820,
          "shares": null,
          "duration_seconds": 1145,
          "engagement_rate": 6.47,
          "engagement_formula": "(Likes [29,400] + Comments [1,820]) / Views [482,500] * 100"
        },
        "sentiment": {
          "positive": 78.4,
          "neutral": 16.2,
          "negative": 5.4,
          "sample_size": 250,
          "caption_sentiment": "positive",
          "comments_sentiment": "predominantly_positive",
          "sampling_limitations": "DEMO DATA — NOT LIVE. Sample reflects 250 illustrative community comments.",
          "themes": ["Architecture & Code Quality", "Framework Comparisons", "Production Reliability"]
        },
        "content_intelligence": {
          "keywords": [
            {"word": "agents", "count": 28},
            {"word": "production", "count": 19},
            {"word": "architecture", "count": 14},
            {"word": "latency", "count": 11},
            {"word": "evals", "count": 9}
          ],
          "hashtags": [
            {"tag": "#artificialintelligence", "count": 1},
            {"tag": "#agenticai", "count": 1},
            {"tag": "#softwareengineering", "count": 1}
          ],
          "topics": [
            "Artificial Intelligence & Machine Learning",
            "Software Engineering & Dev"
          ],
          "caption_readability": {
            "reading_ease_score": 68.2,
            "reading_level": "Standard (Easily Scannable Social Copy)",
            "avg_sentence_length": 14.2,
            "word_count": 185
          },
          "hook_clarity": {
            "clarity_rating": "Strong Hook (Compelling, punchy opening)",
            "has_question": true,
            "opening_length_chars": 88,
            "hook_text": "Why do 80% of autonomous LLM agents fail in production within the first 48 hours?"
          },
          "cta_presence": {
            "has_cta": true,
            "detected_types": ["Profile Link (Bio CTA)", "Comment Prompt (Engagement CTA)"],
            "summary": "Detected 2 active call-to-action directive(s)."
          },
          "themes": [
            "Artificial Intelligence & Machine Learning",
            "Software Engineering & Dev"
          ]
        },
        "recommendations": [
          {
            "action": "Produce a companion deep-dive on latency benchmarking for multi-agent loops.",
            "evidence": "Comments frequently mentioned latency overhead as their primary production bottleneck.",
            "goal": "Capture qualified developer mindshare on the highest-friction technical topic.",
            "confidence": "high",
            "limitations": "Technical follow-ups appeal specifically to experienced engineers."
          },
          {
            "action": "Pin a top comment containing GitHub repository links and reproduction steps.",
            "evidence": "22% of analyzed comments requested source code and boilerplate configurations.",
            "goal": "Reduce viewer bounce rate and establish high reference authority.",
            "confidence": "high",
            "limitations": "Requires maintaining updated repository dependencies."
          },
          {
            "action": "Preserve the 12-18 minute video pacing for complex engineering tutorials.",
            "evidence": "The 19-minute runtime achieved a 6.47% engagement rate, beating the 4.2% domain average.",
            "goal": "Sustain long-tail YouTube search algorithm shelf-life.",
            "confidence": "medium",
            "limitations": "Algorithmic distribution depends on initial 24-hour viewer click-through rate."
          }
        ],
        "transparency": {
          "data_source": "DEMO DATA — NOT LIVE (Simulated Dataset for Evaluation)",
          "retrieved_fields": ["views", "likes", "comments", "duration_seconds", "title", "description", "tags"],
          "missing_fields": ["shares", "audience_demographics", "video_visual_frames"],
          "authorization_status": "Demo Mode (Zero API Keys Required)",
          "timestamp": "2026-10-20T10:00:00Z",
          "processing_limitations": [
            "DEMO DATA — NOT LIVE. Designed for interface preview and pipeline verification.",
            "Shares are not publicly exposed via YouTube Data API v3.",
            "Audio and video frame contents are not inspected without visual compute pipeline."
          ]
        },
        "created_at": "2026-10-20T10:00:00Z"
      },
      "instagram_demo": {
        "id": "demo-ig-002",
        "submitted_url": "https://www.instagram.com/reel/REEL_ID_DEMO/",
        "normalized_url": "https://www.instagram.com/reel/REEL_ID_DEMO/",
        "platform": "instagram",
        "content_type": "reel",
        "content_id": "REEL_ID_DEMO",
        "title": "3 Ergonomic Desk Upgrades That Actually Fixed My Back Pain",
        "creator": "StudioMinimal",
        "author_url": "https://www.instagram.com/studiominimal",
        "published_at": "2026-10-12T16:00:00Z",
        "thumbnail_url": "https://images.unsplash.com/photo-1593642632823-8f785ba67e45?w=800&auto=format&fit=crop&q=80",
        "permalink": "https://www.instagram.com/reel/REEL_ID_DEMO/",
        "retrieval_status": "demo",
        "is_demo": true,
        "metrics": {
          "views": 218000,
          "likes": 18450,
          "comments": 612,
          "shares": 3420,
          "duration_seconds": 42,
          "engagement_rate": 10.31,
          "engagement_formula": "(Likes [18,450] + Comments [612] + Shares [3,420]) / Views [218,000] * 100"
        },
        "sentiment": {
          "positive": 84.1,
          "neutral": 11.2,
          "negative": 4.7,
          "sample_size": 180,
          "caption_sentiment": "positive",
          "comments_sentiment": "predominantly_positive",
          "sampling_limitations": "DEMO DATA — NOT LIVE. Sample reflects 180 simulated Instagram comments.",
          "themes": ["Product Recommendations", "Physical Ergonomics", "Aesthetic Setup"]
        },
        "content_intelligence": {
          "keywords": [
            {"word": "desk", "count": 14},
            {"word": "chair", "count": 9},
            {"word": "posture", "count": 8},
            {"word": "setup", "count": 7},
            {"word": "workspace", "count": 6}
          ],
          "hashtags": [
            {"tag": "#desktour", "count": 1},
            {"tag": "#workspacegoals", "count": 1},
            {"tag": "#ergonomics", "count": 1}
          ],
          "topics": [
            "Tech Hardware & Consumer Electronics",
            "Fitness, Health & Wellness"
          ],
          "caption_readability": {
            "reading_ease_score": 82.5,
            "reading_level": "Very Easy (Casual / Conversational)",
            "avg_sentence_length": 8.4,
            "word_count": 92
          },
          "hook_clarity": {
            "clarity_rating": "Strong Hook (Compelling, punchy opening)",
            "has_question": false,
            "opening_length_chars": 58,
            "hook_text": "Stop buying expensive chairs until you fix these 3 things."
          },
          "cta_presence": {
            "has_cta": true,
            "detected_types": ["Save / Bookmark CTA", "Profile Link (Bio CTA)"],
            "summary": "Detected 2 active call-to-action directive(s)."
          },
          "themes": [
            "Tech Hardware & Consumer Electronics",
            "Fitness, Health & Wellness"
          ]
        },
        "recommendations": [
          {
            "action": "Emphasize high-save potential in the caption with 'Save this checklist for your next setup refresh'.",
            "evidence": "This Reel generated 3,420 shares, showing high utility-based bookmark affinity.",
            "goal": "Trigger Instagram algorithm save-signals to boost distribution to Explore feeds.",
            "confidence": "high",
            "limitations": "Saves reflect utility intent but vary across product price tiers."
          },
          {
            "action": "Keep short-form video durations strictly between 30 and 45 seconds.",
            "evidence": "42-second duration maintained 10.31% engagement rate without audience dropoff.",
            "goal": "Maximize completion rate and replay loop metrics.",
            "confidence": "medium",
            "limitations": "Completion rate data requires direct Meta Insights OAuth access."
          }
        ],
        "transparency": {
          "data_source": "DEMO DATA — NOT LIVE (Simulated Dataset for Evaluation)",
          "retrieved_fields": ["views", "likes", "comments", "shares", "caption", "timestamp"],
          "missing_fields": ["profile_visits", "follower_attribution"],
          "authorization_status": "Demo Mode (Zero API Keys Required)",
          "timestamp": "2026-10-20T10:00:00Z",
          "processing_limitations": [
            "DEMO DATA — NOT LIVE. Real Instagram analysis requires linked Meta Business Accounts.",
            "No private user DMs or account passwords accessed."
          ]
        },
        "created_at": "2026-10-20T10:00:00Z"
      },
      "x_demo": {
        "id": "demo-x-003",
        "submitted_url": "https://x.com/techinsights/status/1789012345678901234",
        "normalized_url": "https://x.com/techinsights/status/1789012345678901234",
        "platform": "x",
        "content_type": "post",
        "content_id": "1789012345678901234",
        "title": "We analyzed 10,000 top SaaS landing pages in 2026...",
        "creator": "Tech Insights (@techinsights)",
        "author_url": "https://x.com/techinsights",
        "published_at": "2026-10-18T18:15:00Z",
        "thumbnail_url": "https://images.unsplash.com/photo-1551288049-bebda4e38f71?w=800&auto=format&fit=crop&q=80",
        "permalink": "https://x.com/techinsights/status/1789012345678901234",
        "retrieval_status": "demo",
        "is_demo": true,
        "metrics": {
          "views": 340000,
          "likes": 8200,
          "comments": 410,
          "shares": 1950,
          "reposts": 1950,
          "engagement_rate": 3.11,
          "engagement_formula": "(Likes [8,200] + Replies [410] + Reposts [1,950]) / Impressions [340,000] * 100"
        },
        "sentiment": {
          "positive": 72.5,
          "neutral": 21.0,
          "negative": 6.5,
          "sample_size": 150,
          "caption_sentiment": "positive",
          "comments_sentiment": "predominantly_positive",
          "sampling_limitations": "DEMO DATA — NOT LIVE. 150 simulated replies evaluated.",
          "themes": ["Conversion Optimization", "Hero Section Copy", "Pricing Transparency"]
        },
        "content_intelligence": {
          "keywords": [
            {"word": "conversion", "count": 12},
            {"word": "landing", "count": 10},
            {"word": "pages", "count": 9},
            {"word": "pricing", "count": 7},
            {"word": "visitors", "count": 6}
          ],
          "hashtags": [
            {"tag": "#saas", "count": 1},
            {"tag": "#growth", "count": 1}
          ],
          "topics": [
            "Business & Creator Economy",
            "Software Engineering & Dev"
          ],
          "caption_readability": {
            "reading_ease_score": 64.0,
            "reading_level": "Standard (Easily Scannable Social Copy)",
            "avg_sentence_length": 11.2,
            "word_count": 78
          },
          "hook_clarity": {
            "clarity_rating": "Strong Hook (Compelling, punchy opening)",
            "has_question": false,
            "opening_length_chars": 52,
            "hook_text": "We analyzed 10,000 top SaaS landing pages in 2026."
          },
          "cta_presence": {
            "has_cta": true,
            "detected_types": ["Share / Amplification CTA", "Follower Growth CTA"],
            "summary": "Detected 2 active call-to-action directive(s)."
          },
          "themes": [
            "Business & Creator Economy",
            "Software Engineering & Dev"
          ]
        },
        "recommendations": [
          {
            "action": "Convert the statistical breakdown into a visual infographic card for reply-thread amplification.",
            "evidence": "Data-heavy X posts generate 2.4x more reposts when accompanied by clean visual summaries.",
            "goal": "Increase second-degree feed impressions from quoted reposts.",
            "confidence": "high",
            "limitations": "Image compression on mobile X client may impact small font readability."
          },
          {
            "action": "End the initial post with an explicit debate prompt on pricing page design.",
            "evidence": "410 replies achieved a solid baseline, but the debate quickly centered on freemium models.",
            "goal": "Rank into 'Relevant Conversations' algorithmic buckets on X.",
            "confidence": "medium",
            "limitations": "Debate prompts can occasionally attract off-topic spam."
          }
        ],
        "transparency": {
          "data_source": "DEMO DATA — NOT LIVE (Simulated Dataset for Evaluation)",
          "retrieved_fields": ["impression_count", "like_count", "reply_count", "retweet_count", "text"],
          "missing_fields": ["profile_clicks", "link_clicks"],
          "authorization_status": "Demo Mode (Zero API Keys Required)",
          "timestamp": "2026-10-20T10:00:00Z",
          "processing_limitations": [
            "DEMO DATA — NOT LIVE. Real live X API analysis requires X_BEARER_TOKEN.",
            "X Free tier has strict monthly read quotas."
          ]
        },
        "created_at": "2026-10-20T10:00:00Z"
      }
    }
    """;

    private final Map<String, Map<String, Object>> datasets;
    private final ObjectMapper objectMapper;

    public DemoDataService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        try {
            this.datasets = objectMapper.readValue(DEMO_JSON, new TypeReference<>() {});
        } catch (Exception e) {
            throw new IllegalStateException("Failed to initialize TRENDVEX demo datasets", e);
        }
    }

    public Map<String, Map<String, Object>> getAllDatasets() {
        return datasets;
    }

    public Map<String, Object> copyDataset(String key) {
        Map<String, Object> original = datasets.get(key);
        if (original == null) {
            return null;
        }
        try {
            String json = objectMapper.writeValueAsString(original);
            return objectMapper.readValue(json, new TypeReference<LinkedHashMap<String, Object>>() {});
        } catch (Exception e) {
            return new LinkedHashMap<>(original);
        }
    }
}
