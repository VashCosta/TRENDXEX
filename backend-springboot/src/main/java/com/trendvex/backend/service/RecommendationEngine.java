package com.trendvex.backend.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class RecommendationEngine {

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> generateRecommendations(
            String platform,
            String contentType,
            Map<String, Object> metrics,
            Map<String, Object> sentimentData,
            Map<String, Object> contentIntel
    ) {
        List<Map<String, Object>> recs = new ArrayList<>();

        Map<String, Object> hookClarity = (Map<String, Object>) contentIntel.getOrDefault("hook_clarity", Map.of());
        Map<String, Object> ctaInfo = (Map<String, Object>) contentIntel.getOrDefault("cta_presence", Map.of());
        List<Object> hashtags = (List<Object>) contentIntel.getOrDefault("hashtags", List.of());

        boolean hasCta = Boolean.TRUE.equals(ctaInfo.get("has_cta"));
        if (!hasCta) {
            recs.add(rec(
                    "Integrate a single, clear conversational prompt in your caption or pinned comment.",
                    "Zero explicit calls-to-action were detected in the caption text.",
                    "Spark qualified audience comments and stimulate algorithmic engagement cues.",
                    "high",
                    "Engagement increases rely on viewers finding the prompt relevant to the video topic."
            ));
        } else {
            List<String> detectedTypesList = (List<String>) ctaInfo.getOrDefault("detected_types", List.of());
            String detectedTypes = String.join(", ", detectedTypesList);
            recs.add(rec(
                    "Refine the existing call-to-action (" + detectedTypes + ") to be more specific to audience inquiries.",
                    "A CTA was detected (" + detectedTypes + ").",
                    "Improve comment depth beyond one-word responses by posing open-ended debate questions.",
                    "medium",
                    "Viewer comment willingness depends heavily on creator-viewer trust."
            ));
        }

        int openingLen = asInt(hookClarity.get("opening_length_chars"), 0);
        boolean hasQuestion = Boolean.TRUE.equals(hookClarity.get("has_question"));
        if (openingLen > 140) {
            recs.add(rec(
                    "Shorten the opening hook line to under 120 characters before the platform line break fold.",
                    "Opening line length is " + openingLen + " characters, which may be truncated on mobile feeds.",
                    "Prevent viewer scroll-past and immediately communicate the core value proposition.",
                    "high",
                    "Short hooks improve first-second retention but cannot compensate for weak content payoff."
            ));
        } else if (!hasQuestion) {
            recs.add(rec(
                    "Experiment with leading with an intriguing question or tension-building statement.",
                    "The opening hook does not utilize a question mark or mystery gap.",
                    "Stimulate cognitive curiosity to increase initial watch time or caption reading rate.",
                    "medium",
                    "Excessive sensationalism risks high churn if not genuinely answered."
            ));
        }

        int tagCount = hashtags.size();
        String platformCap = platform != null && !platform.isEmpty()
                ? Character.toUpperCase(platform.charAt(0)) + platform.substring(1)
                : "the platform";
        if (tagCount == 0) {
            recs.add(rec(
                    "Incorporate 3 to 5 specific descriptive tags relevant to your exact niche.",
                    "No hashtags were detected in the caption or description.",
                    "Assist search indexing and categorical classification on " + platformCap + ".",
                    "medium",
                    "Tags help platform categorizers but do not guarantee feed placement or reach."
            ));
        } else if (tagCount > 10) {
            recs.add(rec(
                    "Reduce hashtag count to 3-5 hyper-targeted niche tags rather than broad generic terms.",
                    tagCount + " hashtags detected. High tag density can dilute thematic topical indexing.",
                    "Clarify categorical relevance signals for the platform recommendation algorithm.",
                    "high",
                    "Algorithm weight given to tags varies by platform and updates frequently."
            ));
        }

        String audienceSentiment = String.valueOf(sentimentData.getOrDefault("comments_sentiment", ""));
        int sampleSize = asInt(sentimentData.get("sample_size"), 0);
        if (sampleSize > 0 && "predominantly_critical".equals(audienceSentiment)) {
            recs.add(rec(
                    "Address recurring feedback themes or counter-arguments in a follow-up piece.",
                    sentimentData.getOrDefault("negative", 0) + "% of the " + sampleSize + " analyzed comments expressed criticism or counter-points.",
                    "Demonstrate responsiveness, clarify misunderstandings, and turn friction into engaging dialogue.",
                    "high",
                    "Only a sample of public comments was analyzed; tone may not represent silent viewers."
            ));
        } else if (sampleSize > 0 && "predominantly_positive".equals(audienceSentiment)) {
            recs.add(rec(
                    "Double down on this format or subtopic with a recurring series or part two.",
                    sentimentData.getOrDefault("positive", 0) + "% of analyzed comments showed strong positive community affinity.",
                    "Capitalize on validated audience interest to build loyal viewership.",
                    "high",
                    "Sequels generally experience diminishing returns if format isn't refreshed."
            ));
        } else {
            recs.add(rec(
                    "Pin a comment asking a specific polarizing or opinion-based question to initiate discussions.",
                    "Comment volume or audience sentiment distribution is moderate / neutral.",
                    "Activate casual viewers into active comment contributors.",
                    "medium",
                    "Does not guarantee comment volume if total impressions remain low."
            ));
        }

        return recs.subList(0, Math.min(4, recs.size()));
    }

    private Map<String, Object> rec(String action, String evidence, String goal, String confidence, String limitations) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("action", action);
        m.put("evidence", evidence);
        m.put("goal", goal);
        m.put("confidence", confidence);
        m.put("limitations", limitations);
        return m;
    }

    private int asInt(Object obj, int fallback) {
        if (obj instanceof Number n) {
            return n.intValue();
        }
        return fallback;
    }
}
