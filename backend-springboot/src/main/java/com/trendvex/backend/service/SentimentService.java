package com.trendvex.backend.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class SentimentService {

    private static final Set<String> POSITIVE_WORDS = Set.of(
            "great", "awesome", "amazing", "love", "excellent", "best", "fantastic", "brilliant",
            "helpful", "insightful", "valuable", "super", "clean", "smooth", "perfect", "favorite",
            "inspiring", "genius", "cool", "fire", "goat", "masterpiece", "informative", "underrated",
            "good", "nice", "enjoyed", "fascinating", "recommend", "liked", "gem", "pro", "impressive",
            "legend", "stellar", "gold", "sublime", "solid", "incredible", "beautiful", "mustwatch"
    );

    private static final Set<String> NEGATIVE_WORDS = Set.of(
            "terrible", "horrible", "awful", "bad", "worst", "hate", "boring", "useless", "trash",
            "waste", "clickbait", "disappointed", "disappointing", "annoying", "poor", "confusing",
            "misleading", "overrated", "scam", "wrong", "fake", "cringe", "cringey", "stupid",
            "garbage", "broken", "laggy", "fail", "failed", "unhelpful", "pointless", "flawed", "ridiculous"
    );

    private static final Set<String> NEGATION_WORDS = Set.of(
            "not", "no", "never", "hardly", "barely", "scarcely", "without",
            "isn't", "aren't", "wasn't", "don't", "doesn't", "can't", "won't"
    );

    private static final Pattern TOKEN_PATTERN = Pattern.compile("\\b[a-zA-Z']+\\b");

    public record TextSentiment(double score, String label) {
    }

    public TextSentiment analyzeText(String text) {
        if (text == null || text.isEmpty()) {
            return new TextSentiment(0.0, "neutral");
        }

        List<String> tokens = new ArrayList<>();
        Matcher matcher = TOKEN_PATTERN.matcher(text.toLowerCase());
        while (matcher.find()) {
            tokens.add(matcher.group());
        }

        if (tokens.isEmpty()) {
            return new TextSentiment(0.0, "neutral");
        }

        double score = 0.0;
        boolean negate = false;

        for (String word : tokens) {
            if (NEGATION_WORDS.contains(word)) {
                negate = true;
                continue;
            }

            double wordVal = 0.0;
            if (POSITIVE_WORDS.contains(word)) {
                wordVal = 1.0;
            } else if (NEGATIVE_WORDS.contains(word)) {
                wordVal = -1.0;
            }

            if (wordVal != 0.0) {
                if (negate) {
                    wordVal *= -0.75;
                    negate = false;
                }
                score += wordVal;
            }
        }

        double normalized = Math.max(-1.0, Math.min(1.0, score / Math.max(1.0, tokens.size() * 0.15)));
        String label;
        if (normalized > 0.15) {
            label = "positive";
        } else if (normalized < -0.15) {
            label = "negative";
        } else {
            label = "neutral";
        }
        return new TextSentiment(normalized, label);
    }

    public Map<String, Object> analyzeDataset(String captionText, List<String> comments) {
        TextSentiment captionRes = analyzeText(captionText != null ? captionText : "");
        String captionLabel = captionRes.label();
        boolean hasCaption = captionText != null && !captionText.isEmpty();

        if (comments == null || comments.isEmpty()) {
            double posPct = "positive".equals(captionLabel) ? 100.0 : 0.0;
            double neuPct = "neutral".equals(captionLabel) ? 100.0 : 0.0;
            double negPct = "negative".equals(captionLabel) ? 100.0 : 0.0;

            Map<String, Object> out = new LinkedHashMap<>();
            out.put("positive", posPct);
            out.put("neutral", neuPct);
            out.put("negative", negPct);
            out.put("sample_size", hasCaption ? 1 : 0);
            out.put("caption_sentiment", hasCaption ? captionLabel : "unavailable");
            out.put("comments_sentiment", "no_comments_accessible");
            out.put("sampling_limitations",
                    "Only creator caption text was analyzed. Public audience comments were not accessible via the authorized API or have been disabled.");
            out.put("themes", hasCaption ? List.of("Creator Announcement") : List.of());
            return out;
        }

        int posCount = 0;
        int neuCount = 0;
        int negCount = 0;
        for (String c : comments) {
            String label = analyzeText(c).label();
            if ("positive".equals(label)) {
                posCount++;
            } else if ("negative".equals(label)) {
                negCount++;
            } else {
                neuCount++;
            }
        }

        int total = comments.size();
        double posPct = round1((posCount / (double) total) * 100.0);
        double neuPct = round1((neuCount / (double) total) * 100.0);
        double negPct = round1((negCount / (double) total) * 100.0);

        String audienceSentiment;
        if (posPct >= 55.0) {
            audienceSentiment = "predominantly_positive";
        } else if (negPct >= 35.0) {
            audienceSentiment = "predominantly_critical";
        } else if (posPct > negPct + 15.0) {
            audienceSentiment = "favorable_leaning";
        } else {
            audienceSentiment = "mixed_or_neutral";
        }

        List<String> themes = new ArrayList<>();
        String sampleText = String.join(" ", comments).toLowerCase();
        if (containsAny(sampleText, "help", "how", "question", "where", "why", "tutorial")) {
            themes.add("Inquiries & How-To Questions");
        }
        if (containsAny(sampleText, "love", "agree", "accurate", "spot on", "great video", "thanks")) {
            themes.add("Community Affirmation");
        }
        if (containsAny(sampleText, "disagree", "wrong", "missed", "actually", "debate")) {
            themes.add("Counter-Arguments & Discussion");
        }
        if (containsAny(sampleText, "audio", "sound", "volume", "music", "mic")) {
            themes.add("Production & Audio Feedback");
        }
        if (themes.isEmpty()) {
            themes.add("General Audience Engagement");
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("positive", posPct);
        out.put("neutral", neuPct);
        out.put("negative", negPct);
        out.put("sample_size", total);
        out.put("caption_sentiment", captionLabel);
        out.put("comments_sentiment", audienceSentiment);
        out.put("sampling_limitations",
                String.format("Analysis evaluated %d recent public comments returned by the authorized platform API endpoint. It does not represent full historical replies.", total));
        out.put("themes", themes);
        return out;
    }

    private boolean containsAny(String text, String... terms) {
        for (String t : terms) {
            if (text.contains(t)) {
                return true;
            }
        }
        return false;
    }

    private double round1(double val) {
        return Math.round(val * 10.0) / 10.0;
    }
}
