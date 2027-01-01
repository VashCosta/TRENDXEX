package com.trendvex.backend.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class TopicService {

    private static final Set<String> STOPWORDS = Set.of(
            "a", "about", "above", "after", "again", "against", "all", "am", "an", "and", "any", "are",
            "aren't", "as", "at", "be", "because", "been", "before", "being", "below", "between", "both",
            "but", "by", "can't", "cannot", "could", "couldn't", "did", "didn't", "do", "does", "doesn't",
            "doing", "don't", "down", "during", "each", "few", "for", "from", "further", "had", "hadn't",
            "has", "hasn't", "have", "haven't", "having", "he", "he'd", "he'll", "he's", "her", "here",
            "here's", "hers", "herself", "him", "himself", "his", "how", "how's", "i", "i'd", "i'll",
            "i'm", "i've", "if", "in", "into", "is", "isn't", "it", "it's", "its", "itself", "let's",
            "me", "more", "most", "mustn't", "my", "myself", "no", "nor", "not", "of", "off", "on", "once",
            "only", "or", "other", "ought", "our", "ours", "ourselves", "out", "over", "own", "same",
            "shan't", "she", "she'd", "she'll", "she's", "should", "shouldn't", "so", "some", "such",
            "than", "that", "that's", "the", "their", "theirs", "them", "themselves", "then", "there",
            "there's", "these", "they", "they'd", "they'll", "they're", "they've", "this", "those",
            "through", "to", "too", "under", "until", "up", "very", "was", "wasn't", "we", "we'd",
            "we'll", "we're", "we've", "were", "weren't", "what", "what's", "when", "when's", "where",
            "where's", "which", "while", "who", "who's", "whom", "why", "why's", "with", "won't",
            "would", "wouldn't", "you", "you'd", "you'll", "you're", "you've", "your", "yours",
            "yourself", "yourselves", "https", "http", "com", "www", "via", "amp"
    );

    private record CtaPattern(Pattern pattern, String label) {
    }

    private static final List<CtaPattern> CTA_PATTERNS = List.of(
            new CtaPattern(Pattern.compile("\\b(link in bio|check bio)\\b", Pattern.CASE_INSENSITIVE), "Profile Link (Bio CTA)"),
            new CtaPattern(Pattern.compile("\\b(comment below|drop a comment|leave a comment|tell me in the comments)\\b", Pattern.CASE_INSENSITIVE), "Comment Prompt (Engagement CTA)"),
            new CtaPattern(Pattern.compile("\\b(subscribe|sub to the channel|hit subscribe)\\b", Pattern.CASE_INSENSITIVE), "Channel Subscription CTA"),
            new CtaPattern(Pattern.compile("\\b(save this|save for later|bookmark)\\b", Pattern.CASE_INSENSITIVE), "Save / Bookmark CTA"),
            new CtaPattern(Pattern.compile("\\b(share this|share with|tag a friend|repost)\\b", Pattern.CASE_INSENSITIVE), "Share / Amplification CTA"),
            new CtaPattern(Pattern.compile("\\b(follow for more|follow us|join the community)\\b", Pattern.CASE_INSENSITIVE), "Follower Growth CTA"),
            new CtaPattern(Pattern.compile("\\b(sign up|register now|download|click below)\\b", Pattern.CASE_INSENSITIVE), "Direct Conversion CTA")
    );

    private static final Map<String, List<String>> DOMAIN_MAPS = new LinkedHashMap<>();

    static {
        DOMAIN_MAPS.put("Artificial Intelligence & Machine Learning",
                List.of("ai", "gpt", "model", "llm", "neural", "prompt", "robot", "algorithm"));
        DOMAIN_MAPS.put("Software Engineering & Dev",
                List.of("code", "developer", "programming", "python", "javascript", "react", "nextjs", "backend", "frontend", "api"));
        DOMAIN_MAPS.put("Business & Creator Economy",
                List.of("growth", "monetization", "business", "creator", "strategy", "revenue", "founder", "sales", "brand"));
        DOMAIN_MAPS.put("Fitness, Health & Wellness",
                List.of("workout", "fitness", "gym", "diet", "nutrition", "health", "exercise", "lifting", "training"));
        DOMAIN_MAPS.put("Tech Hardware & Consumer Electronics",
                List.of("iphone", "apple", "samsung", "camera", "battery", "laptop", "screen", "gadget", "processor"));
        DOMAIN_MAPS.put("Entertainment & Pop Culture",
                List.of("movie", "trailer", "game", "gaming", "music", "episode", "season", "review"));
    }

    private static final Pattern HASHTAG_PATTERN = Pattern.compile("#(\\w+)");
    private static final Pattern KEYWORD_PATTERN = Pattern.compile("\\b[a-zA-Z]{3,20}\\b");
    private static final Pattern WORD_PATTERN = Pattern.compile("\\b[a-zA-Z0-9']+\\b");
    private static final Pattern SYLLABLE_PATTERN = Pattern.compile("[aeiouy]+");

    public List<Map<String, Object>> extractHashtags(String text) {
        if (text == null || text.isEmpty()) {
            return List.of();
        }
        Map<String, Integer> counts = new LinkedHashMap<>();
        Matcher matcher = HASHTAG_PATTERN.matcher(text);
        while (matcher.find()) {
            String tag = matcher.group(1).toLowerCase();
            counts.merge(tag, 1, Integer::sum);
        }
        return counts.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .limit(12)
                .map(e -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("tag", "#" + e.getKey());
                    item.put("count", e.getValue());
                    return item;
                })
                .toList();
    }

    public List<Map<String, Object>> extractKeywords(String text, List<String> extraTags) {
        if (text == null || text.isEmpty()) {
            return List.of();
        }
        Map<String, Integer> counts = new HashMap<>();
        Matcher matcher = KEYWORD_PATTERN.matcher(text.toLowerCase());
        while (matcher.find()) {
            String w = matcher.group();
            if (!STOPWORDS.contains(w)) {
                counts.merge(w, 1, Integer::sum);
            }
        }
        if (extraTags != null) {
            for (String t : extraTags) {
                if (t == null) {
                    continue;
                }
                String clean = t.replaceAll("[^a-zA-Z]", "").toLowerCase();
                if (clean.length() >= 3 && !STOPWORDS.contains(clean)) {
                    counts.merge(clean, 1, Integer::sum);
                }
            }
        }

        return counts.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .limit(10)
                .map(e -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("word", e.getKey());
                    item.put("count", e.getValue());
                    return item;
                })
                .toList();
    }

    public List<String> extractTopics(String text, List<Map<String, Object>> keywords) {
        String textLower = text != null ? text.toLowerCase() : "";
        Set<String> keywordSet = keywords.stream()
                .map(k -> String.valueOf(k.get("word")))
                .collect(Collectors.toSet());

        List<String> topics = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : DOMAIN_MAPS.entrySet()) {
            boolean matched = entry.getValue().stream()
                    .anyMatch(trigger -> textLower.contains(trigger) || keywordSet.contains(trigger));
            if (matched) {
                topics.add(entry.getKey());
            }
        }

        if (topics.isEmpty()) {
            topics.add("General Content & Discussion");
        }
        return topics.subList(0, Math.min(4, topics.size()));
    }

    public Map<String, Object> evaluateReadability(String text) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (text == null || text.isEmpty()) {
            out.put("reading_ease_score", 0);
            out.put("reading_level", "Empty text");
            out.put("avg_sentence_length", 0);
            out.put("word_count", 0);
            return out;
        }

        List<String> sentences = new ArrayList<>();
        for (String s : text.split("[.!?]+")) {
            if (!s.trim().isEmpty()) {
                sentences.add(s.trim());
            }
        }

        List<String> words = new ArrayList<>();
        Matcher wordMatcher = WORD_PATTERN.matcher(text);
        while (wordMatcher.find()) {
            words.add(wordMatcher.group());
        }

        int wordCount = words.size();
        int sentenceCount = Math.max(1, sentences.size());
        double avgSentenceLen = round1(wordCount / (double) sentenceCount);

        int syllables = 0;
        for (String w : words) {
            Matcher sylMatcher = SYLLABLE_PATTERN.matcher(w.toLowerCase());
            int count = 0;
            while (sylMatcher.find()) {
                count++;
            }
            syllables += Math.max(1, count);
        }

        double avgSyllablesPerWord = syllables / (double) Math.max(1, wordCount);
        double fleschScore = round1(206.835 - (1.015 * avgSentenceLen) - (84.6 * avgSyllablesPerWord));
        fleschScore = Math.max(0.0, Math.min(100.0, fleschScore));

        String level;
        if (fleschScore >= 80) {
            level = "Very Easy (Casual / Conversational)";
        } else if (fleschScore >= 60) {
            level = "Standard (Easily Scannable Social Copy)";
        } else if (fleschScore >= 40) {
            level = "Moderately Complex (In-depth breakdown)";
        } else {
            level = "Dense / Academic";
        }

        out.put("reading_ease_score", fleschScore);
        out.put("reading_level", level);
        out.put("avg_sentence_length", avgSentenceLen);
        out.put("word_count", wordCount);
        return out;
    }

    public Map<String, Object> evaluateHook(String text) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (text == null || text.isEmpty()) {
            out.put("clarity_rating", "No caption provided");
            out.put("has_question", false);
            out.put("opening_length_chars", 0);
            out.put("hook_text", "");
            return out;
        }

        String firstLine = null;
        for (String line : text.split("\\R")) {
            if (!line.trim().isEmpty()) {
                firstLine = line.trim();
                break;
            }
        }
        if (firstLine == null) {
            firstLine = text.substring(0, Math.min(120, text.length()));
        }

        boolean hasQuestion = firstLine.contains("?");
        int charCount = firstLine.length();
        String firstLower = firstLine.toLowerCase();

        boolean hasHookTrigger = false;
        for (String w : List.of("why", "how", "the secret", "stop", "never", "watch", "best", "3 things")) {
            if (firstLower.contains(w)) {
                hasHookTrigger = true;
                break;
            }
        }

        String rating;
        if (charCount <= 140 && (hasQuestion || hasHookTrigger)) {
            rating = "Strong Hook (Compelling, punchy opening)";
        } else if (charCount <= 200) {
            rating = "Moderate Hook (Clear context, but lacks urgency)";
        } else {
            rating = "Lengthy Opening (Risk of truncation before 'more' fold)";
        }

        String hookText = firstLine.length() > 120 ? firstLine.substring(0, 120) + "..." : firstLine;

        out.put("clarity_rating", rating);
        out.put("has_question", hasQuestion);
        out.put("opening_length_chars", charCount);
        out.put("hook_text", hookText);
        return out;
    }

    public Map<String, Object> evaluateCta(String text) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (text == null || text.isEmpty()) {
            out.put("has_cta", false);
            out.put("detected_types", List.of());
            out.put("summary", "No call to action present.");
            return out;
        }

        List<String> detected = new ArrayList<>();
        for (CtaPattern cp : CTA_PATTERNS) {
            if (cp.pattern().matcher(text).find()) {
                detected.add(cp.label());
            }
        }

        out.put("has_cta", !detected.isEmpty());
        out.put("detected_types", detected);
        out.put("summary", !detected.isEmpty()
                ? String.format("Detected %d active call-to-action directive(s).", detected.size())
                : "No explicit call-to-action detected in accessible text.");
        return out;
    }

    public Map<String, Object> analyzeContent(String text, List<String> extraTags) {
        List<Map<String, Object>> keywords = extractKeywords(text, extraTags);
        List<Map<String, Object>> hashtags = extractHashtags(text);
        List<String> topics = extractTopics(text, keywords);
        Map<String, Object> readability = evaluateReadability(text);
        Map<String, Object> hook = evaluateHook(text);
        Map<String, Object> cta = evaluateCta(text);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("keywords", keywords);
        out.put("hashtags", hashtags);
        out.put("topics", topics);
        out.put("caption_readability", readability);
        out.put("hook_clarity", hook);
        out.put("cta_presence", cta);
        out.put("themes", topics);
        return out;
    }

    private double round1(double val) {
        return Math.round(val * 10.0) / 10.0;
    }
}
