package com.trendvex.backend.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Dedicated zero-cost X Content Intelligence Engine supporting two explicit
 * analysis types:
 * - POST_CONTENT_ANALYSIS: analyses real retrieved X post text and metadata
 * across 7 dimensions.
 * - PROFILE_IDENTIFICATION: identifies creator/profile metadata honestly
 * without fabricating posts.
 *
 * All outputs are content-quality assessments — NEVER measured audience
 * performance results.
 */
@Service
public class XContentIntelligenceService {

    public static final String TYPE_POST_CONTENT_ANALYSIS = "POST_CONTENT_ANALYSIS";
    public static final String TYPE_PROFILE_IDENTIFICATION = "PROFILE_IDENTIFICATION";

    private static final Pattern URL_PATTERN = Pattern.compile("https?://\\S+", Pattern.CASE_INSENSITIVE);
    private static final Pattern QUESTION_PATTERN = Pattern
            .compile("\\?|\\b(what|which|who|why|how|would you|do you|agree|disagree)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern CTA_PATTERN = Pattern.compile(
            "\\b(comment|reply|share|repost|retweet|tell us|drop your|let us know|vote|poll|follow|subscribe|watch|check out|click|read more|join)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern STORY_TIME_PATTERN = Pattern.compile(
            "\\b(202\\d|today|tonight|yesterday|final|chapter|moment|recap|throwback|breaking|remember|first time|history)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern EMOJI_PATTERN = Pattern.compile("[\\p{So}\\p{Sk}\\x{1F300}-\\x{1FAFF}]");

    public Map<String, Object> analysePost(
            String postText,
            String creator,
            String canonicalUrl,
            String publishedAt,
            List<String> hashtags,
            List<String> mentions,
            boolean hasMedia,
            String retrievalMode) {
        String text = postText == null ? "" : postText.trim();
        List<String> safeHashtags = hashtags != null ? hashtags : List.of();
        List<String> safeMentions = mentions != null ? mentions : List.of();
        List<String> urls = extractUrls(text);

        String textNoUrls = URL_PATTERN.matcher(text).replaceAll("").trim();
        int wordCount = textNoUrls.isEmpty() ? 0 : textNoUrls.split("\\s+").length;
        int charCount = text.length();
        int emojiCount = countMatches(EMOJI_PATTERN, text);
        boolean hasQuestion = QUESTION_PATTERN.matcher(textNoUrls).find();
        boolean hasCta = CTA_PATTERN.matcher(textNoUrls).find();
        boolean hasStoryContext = STORY_TIME_PATTERN.matcher(textNoUrls).find();

        // A. Hook Analysis
        String hookRating;
        String hookDetail;
        if (text.isEmpty()) {
            hookRating = "UNAVAILABLE";
            hookDetail = "No post text was retrieved to evaluate the opening hook.";
        } else if (hasStoryContext && wordCount <= 35) {
            hookRating = "STRONG_CONTEXT";
            hookDetail = "Opens concisely with clear timing or story context (" + wordCount
                    + " words), making the subject immediately recognizable.";
        } else if (wordCount <= 30) {
            hookRating = "CONCISE";
            hookDetail = "Short, scannable opening (" + wordCount + " words) that communicates quickly on a feed.";
        } else {
            hookRating = "DENSE";
            hookDetail = "Longer copy (" + wordCount + " words); tightening the first line could improve scannability.";
        }

        // B. Message Clarity
        String clarityRating = text.isEmpty() ? "UNAVAILABLE"
                : (wordCount >= 4 && wordCount <= 45 ? "CLEAR" : "CHECK_LENGTH");
        String clarityDetail = text.isEmpty()
                ? "Post text is unavailable."
                : (wordCount >= 4 && wordCount <= 45
                        ? "The core message is easy to read in a single glance without excess clutter."
                        : (wordCount < 4
                                ? "Very brief text—context may rely heavily on the attached media."
                                : "Consider breaking longer thoughts into short lines or a follow-up reply."));

        // C. Audience Prompt Analysis
        String promptDetail = hasQuestion
                ? "Includes question phrasing that invites the audience to think or respond."
                : "No direct question detected. The post reads as a statement rather than a conversation starter.";

        // D. CTA Analysis
        String ctaDetail = hasCta
                ? "Contains an explicit next step or invitation for viewers to act."
                : "No explicit call-to-action (such as asking readers to reply, vote, or share) was found in the wording.";

        // E. Hashtag and Mention Analysis (NEVER claims trending!)
        String hashtagDetail = safeHashtags.isEmpty()
                ? "No hashtags were used in this post."
                : "Uses " + safeHashtags.size() + " hashtag(s): " + String.join(", ", safeHashtags)
                        + ". Popularity or trending status is not checked without external research data.";
        String mentionDetail = safeMentions.isEmpty()
                ? "No accounts were tagged."
                : "Tags " + safeMentions.size() + " account(s): " + String.join(", ", safeMentions)
                        + ", directly referencing relevant handles in the conversation.";

        // F. Media Metadata Analysis (NEVER claims visual inspection!)
        String mediaDetail = hasMedia
                ? "A media attachment indicator was detected in the public embed metadata. Visual frames, audio, and video quality were not inspected."
                : "No media attachment was indicated in the retrieved public metadata.";

        // G. Content Structure
        String objective = hasCta || hasQuestion
                ? "Conversation & response prompt"
                : (hasStoryContext ? "Moment highlight / narrative update" : "Informational / statement update");
        String structureDetail = String.format(
                "%d-word %s · %d hashtag(s) · %d mention(s) · %d emoji(s).",
                wordCount,
                objective.toLowerCase(),
                safeHashtags.size(),
                safeMentions.size(),
                emojiCount);

        // H. Deterministic Copy Structure Scorecard (0-100, text signals ONLY — never
        // fake views/likes!)
        int hookScore = text.isEmpty() ? 0
                : Math.min(100,
                        (wordCount >= 5 && wordCount <= 28 ? 60 : (wordCount <= 40 ? 45 : 30))
                                + (hasStoryContext ? 25 : 8)
                                + (emojiCount > 0 ? 10 : 5)
                                + (hasQuestion ? 5 : 0));
        int clarityScore = text.isEmpty() ? 0
                : Math.min(100,
                        (wordCount >= 5 && wordCount <= 35 ? 85 : (wordCount >= 3 && wordCount <= 50 ? 68 : 48))
                                + (urls.size() <= 1 ? 10 : 0)
                                + (safeHashtags.size() <= 3 ? 5 : -10));
        int conversationScore = text.isEmpty() ? 0
                : Math.min(100,
                        (hasQuestion ? 55 : 18)
                                + (hasCta ? 35 : 7)
                                + (wordCount >= 6 ? 10 : 0));
        int discoverabilityScore = text.isEmpty() ? 0
                : Math.min(100,
                        (safeHashtags.isEmpty() ? 15 : (safeHashtags.size() <= 3 ? 52 : 38))
                                + (safeMentions.isEmpty() ? 10 : Math.min(30, safeMentions.size() * 15))
                                + (hasMedia ? 18 : 5));
        int overallScore = text.isEmpty() ? 0
                : (int) Math.round(
                        (hookScore * 0.28) + (clarityScore * 0.24) + (conversationScore * 0.26)
                                + (discoverabilityScore * 0.22));
        String grade = overallScore >= 85 ? "A" : (overallScore >= 72 ? "B" : (overallScore >= 56 ? "C" : "D"));

        List<Map<String, Object>> scoreBreakdown = List.of(
                Map.of("dimension", "Hook", "score", hookScore, "color", "#38BDF8",
                        "tip", hookScore >= 75 ? "Strong, quick opener." : "Open with the boldest detail first."),
                Map.of("dimension", "Clarity", "score", clarityScore, "color", "#8B5CF6",
                        "tip",
                        clarityScore >= 75 ? "Easy to scan at a glance." : "Tighten wording into one punchy line."),
                Map.of("dimension", "Reply Spark", "score", conversationScore, "color", "#EC4899",
                        "tip",
                        hasQuestion || hasCta ? "Gives readers a reason to reply."
                                : "Add one short question at the end."),
                Map.of("dimension", "Discovery", "score", discoverabilityScore, "color", "#FB923C",
                        "tip", (!safeHashtags.isEmpty() && !safeMentions.isEmpty()) ? "Good tagging for reach."
                                : "Add 1–2 topic hashtags or @mentions."));

        Map<String, Object> qualityScores = new LinkedHashMap<>();
        qualityScores.put("overallScore", overallScore);
        qualityScores.put("grade", grade);
        qualityScores.put("hookScore", hookScore);
        qualityScores.put("clarityScore", clarityScore);
        qualityScores.put("conversationScore", conversationScore);
        qualityScores.put("discoverabilityScore", discoverabilityScore);
        qualityScores.put("breakdown", scoreBreakdown);
        qualityScores.put("scoreBasis",
                "Calculated strictly from retrieved wording, tags, mentions, and media indicator — not live view or like counts.");

        List<Map<String, Object>> defaultRewrites = buildDefaultRewrites(textNoUrls, safeHashtags, safeMentions,
                hasQuestion, hasCta);

        Map<String, Object> analysis = new LinkedHashMap<>();
        analysis.put("analysisType", TYPE_POST_CONTENT_ANALYSIS);
        analysis.put("retrievalMode", retrievalMode != null ? retrievalMode : "PUBLIC_METADATA");
        analysis.put("postText", text);
        analysis.put("wordCount", wordCount);
        analysis.put("characterCount", charCount);
        analysis.put("hashtags", safeHashtags);
        analysis.put("mentions", safeMentions);
        analysis.put("urls", urls);
        analysis.put("hasQuestion", hasQuestion);
        analysis.put("hasCta", hasCta);
        analysis.put("emojiCount", emojiCount);
        analysis.put("hasMedia", hasMedia);
        analysis.put("publishedAt", publishedAt);
        analysis.put("creator", creator);
        analysis.put("canonicalUrl", canonicalUrl);
        analysis.put("qualityScores", qualityScores);
        analysis.put("suggestedRewrites", defaultRewrites);

        analysis.put("hookAnalysis", Map.of("rating", hookRating, "summary", hookDetail));
        analysis.put("messageClarity", Map.of("rating", clarityRating, "summary", clarityDetail));
        analysis.put("audiencePrompt", Map.of("present", hasQuestion, "summary", promptDetail));
        analysis.put("ctaAnalysis", Map.of("present", hasCta, "summary", ctaDetail));
        analysis.put("hashtagAnalysis",
                Map.of("count", safeHashtags.size(), "items", safeHashtags, "summary", hashtagDetail));
        analysis.put("mentionAnalysis",
                Map.of("count", safeMentions.size(), "items", safeMentions, "summary", mentionDetail));
        analysis.put("mediaMetadata", Map.of("attached", hasMedia, "visualInspected", false, "summary", mediaDetail));
        analysis.put("contentStructure", Map.of("objective", objective, "summary", structureDetail));
        analysis.put("assessmentNotice",
                "These are content-quality assessments based on retrieved text and metadata — not measured audience-performance results.");
        return analysis;
    }

    public Map<String, Object> buildProfileIdentification(String creator, String handle, String canonicalUrl,
            String retrievalMode) {
        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("analysisType", TYPE_PROFILE_IDENTIFICATION);
        profile.put("retrievalMode", retrievalMode != null ? retrievalMode : "PUBLIC_METADATA");
        profile.put("creator", creator);
        profile.put("username", handle);
        profile.put("profileUrl", canonicalUrl);
        profile.put("note",
                "Recent posts and account performance metrics are not returned from a profile-only public link. Paste an individual X post URL for full content intelligence analysis.");
        profile.put("recentPostsRetrieved", 0);
        return profile;
    }

    public List<Map<String, Object>> buildGroundedPostRecommendations(Map<String, Object> contentAnalysis,
            String platform) {
        List<Map<String, Object>> recs = new ArrayList<>();
        boolean hasCta = Boolean.TRUE.equals(contentAnalysis.get("hasCta"));
        boolean hasQuestion = Boolean.TRUE.equals(contentAnalysis.get("hasQuestion"));
        boolean hasMedia = Boolean.TRUE.equals(contentAnalysis.get("hasMedia"));
        @SuppressWarnings("unchecked")
        List<String> hashtags = contentAnalysis.get("hashtags") instanceof List<?> hl ? (List<String>) hl : List.of();
        @SuppressWarnings("unchecked")
        List<String> mentions = contentAnalysis.get("mentions") instanceof List<?> ml ? (List<String>) ml : List.of();

        if (!hasQuestion && !hasCta) {
            recs.add(makeStructuredRec(
                    platform,
                    "Add a short question to spark replies",
                    "Missing conversation prompt",
                    "The retrieved post text contains no question or call-to-action.",
                    "A simple, specific prompt can give readers an easy reason to respond instead of scrolling past.",
                    "Append one brief, topic-specific question right after the main sentence (or post it immediately as the first reply).",
                    "Replies (once tracking is available)",
                    "More direct responses compared with statement-only posts over a matched window.",
                    "MEDIUM",
                    "Content-structure suggestion only; live reply counts require additional authorized X API access.",
                    90.0));
        }

        if (hasMedia) {
            recs.add(makeStructuredRec(
                    platform,
                    "Add clear context framing your attached media",
                    "Media attachment detected without visual description",
                    "A media attachment indicator was retrieved, and the copy alone leaves visual details implicit.",
                    "Brief descriptive framing helps readers instantly understand why the clip or image matters before stopping to watch or tap.",
                    "Add alt text describing the key moment and include one line teasing what viewers will see in the attachment.",
                    "Impressions & replies (once tracking is available)",
                    "Clearer readability and accessibility across feed previews.",
                    "MEDIUM",
                    "Visual content itself was not inspected—only the attachment indicator was retrieved.",
                    84.0));
        }

        if (!mentions.isEmpty()) {
            recs.add(makeStructuredRec(
                    platform,
                    "Keep tagging relevant accounts purposefully",
                    "Active mentions identified (" + String.join(", ", mentions) + ")",
                    "The post directly tags " + mentions.size() + " account(s): " + String.join(", ", mentions) + ".",
                    "Clear mentions link your update to the right people and audiences without adding clutter.",
                    "When sharing follow-up updates on this topic, pair tagged handles with one clear prompt asking readers to weigh in on their moment.",
                    "Mentions & reposts (once tracking is available)",
                    "Stronger contextual clarity for fans of the tagged accounts.",
                    "LOW",
                    "Live amplification and repost counts are unavailable in metadata-only mode.",
                    76.0));
        } else if (hashtags.isEmpty()) {
            recs.add(makeStructuredRec(
                    platform,
                    "Test one focused topic hashtag",
                    "No hashtags present in the post wording",
                    "Zero hashtags were extracted from the retrieved post text.",
                    "A single relevant topic tag can categorize the post for readers searching that subject.",
                    "Add 1 concise, directly relevant hashtag at the end of your next post on this topic.",
                    "Impressions (once tracking is available)",
                    "Cleaner topical categorization without overcrowding the text.",
                    "LOW",
                    "Trending status of hashtags is not measured without external research access.",
                    72.0));
        }

        return recs;
    }

    public Map<String, Object> buildDataCoverage(String analysisType, Map<String, Object> contentAnalysis,
            boolean perfAvailable) {
        List<String> retrieved = new ArrayList<>();
        List<String> unavailable = new ArrayList<>();

        if (TYPE_PROFILE_IDENTIFICATION.equals(analysisType)) {
            retrieved.add("Creator display name & handle");
            retrieved.add("Canonical profile URL");
            unavailable.add("Follower, following & post counts");
            unavailable.add("Recent posts timeline");
            unavailable.add("Post views, likes, replies, reposts & quotes");
        } else {
            retrieved.add("Creator name & @handle");
            if (contentAnalysis.get("postText") != null && !String.valueOf(contentAnalysis.get("postText")).isBlank()) {
                retrieved.add("Original post text & wording");
            }
            if (contentAnalysis.get("publishedAt") != null) {
                retrieved.add("Publication date");
            } else {
                unavailable.add("Publication date");
            }
            retrieved.add("Hashtags, mentions & URLs");
            retrieved.add("Media attachment indicator");
            if (!perfAvailable) {
                unavailable.add("Impressions / views");
                unavailable.add("Likes, replies, reposts & quotes");
                unavailable.add("Follower & following counts");
                unavailable.add("Video view counts");
                unavailable.add("Visual media inspection");
            }
        }
        unavailable.add("Private audience analytics & demographics");

        Map<String, Object> cov = new LinkedHashMap<>();
        cov.put("retrieved", retrieved);
        cov.put("unavailable", unavailable);
        return cov;
    }

    private Map<String, Object> makeStructuredRec(
            String platform,
            String title,
            String opportunity,
            String evidence,
            String whyUseful,
            String exactAction,
            String metricIfAvailable,
            String expectedObservation,
            String confidence,
            String limitations,
            double priorityScore) {
        Map<String, Object> rd = new LinkedHashMap<>();
        rd.put("id", "XC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        rd.put("platform", platform);
        rd.put("problemCategory", "CONTENT_INTELLIGENCE");
        rd.put("title", title);
        rd.put("action", title);
        rd.put("identifiedOpportunity", opportunity);
        rd.put("supportingObservation", evidence);
        rd.put("supportingContentEvidence", evidence);
        rd.put("whyTest", whyUseful);
        rd.put("whyUseful", whyUseful);
        rd.put("proposedChange", exactAction);
        rd.put("exactAction", exactAction);
        rd.put("howToImplement", exactAction);
        rd.put("primaryMetric", metricIfAvailable);
        rd.put("expectedMetricToObserve", metricIfAvailable);
        rd.put("expectedObservation", expectedObservation);
        rd.put("secondaryMetrics", "replies, reposts");
        rd.put("evaluationWindow", "7 days");
        rd.put("confidenceLevel", confidence);
        rd.put("limitations", limitations);
        rd.put("evidenceIds", List.of("EV-003"));
        rd.put("evidenceStrength", confidence);
        rd.put("priorityScore", priorityScore);
        rd.put("status", "PENDING");
        return rd;
    }

    private List<Map<String, Object>> buildDefaultRewrites(
            String text, List<String> hashtags, List<String> mentions, boolean hasQuestion, boolean hasCta) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        String base = text.endsWith(".") ? text : text + ".";
        String tagSuffix = hashtags.isEmpty() ? "" : (" " + String.join(" ", hashtags));
        List<Map<String, Object>> out = new ArrayList<>();

        out.add(Map.of(
                "label", "Reply-Spark Version",
                "goal", "Invites readers to share their opinion",
                "text", hasQuestion || hasCta ? base
                        : (base + "\n\nWhat's your favorite memory from this moment? Drop it below.")));

        out.add(Map.of(
                "label", "Punchy Hook Version",
                "goal", "Faster scroll-stopping opening",
                "text", "Still thinking about this moment.\n\n" + base + (hasQuestion ? "" : "\nAgree or disagree?")));

        String discoveryText = hashtags.isEmpty()
                ? base + "\n\nWhat stands out most to you here? #Sports #Throwback"
                : base + tagSuffix + "\n\nWould you put this in your top 3?";
        out.add(Map.of(
                "label", "Reach & Discovery Version",
                "goal", "Adds clean topic framing and a closing prompt",
                "text", discoveryText.trim()));

        return out;
    }

    private List<String> extractUrls(String text) {
        Set<String> urls = new LinkedHashSet<>();
        Matcher m = URL_PATTERN.matcher(text);
        while (m.find()) {
            urls.add(m.group(0));
        }
        return new ArrayList<>(urls);
    }

    private int countMatches(Pattern pattern, String text) {
        int c = 0;
        Matcher m = pattern.matcher(text);
        while (m.find())
            c++;
        return c;
    }
}
