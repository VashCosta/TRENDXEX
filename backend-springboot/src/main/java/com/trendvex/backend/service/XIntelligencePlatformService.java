package com.trendvex.backend.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.model.AnalysisRecord;
import com.trendvex.backend.model.ManualResearchImport;
import com.trendvex.backend.model.ProviderUsageRecord;
import com.trendvex.backend.model.XCompetitor;
import com.trendvex.backend.model.XImportedPost;
import com.trendvex.backend.provider.GeminiAiProvider;
import com.trendvex.backend.provider.GrokAiProvider;
import com.trendvex.backend.repository.AnalysisRecordRepository;
import com.trendvex.backend.repository.ManualResearchImportRepository;
import com.trendvex.backend.repository.ProviderUsageRecordRepository;
import com.trendvex.backend.repository.XCompetitorRepository;
import com.trendvex.backend.repository.XImportedPostRepository;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class XIntelligencePlatformService {

    public static final String UNAVAILABLE = "N/A";
    private static final Pattern HASHTAG_RE = Pattern.compile("#([A-Za-z0-9_]+)");
    private static final Pattern WORD_RE = Pattern.compile("\\b[a-zA-Z]{4,}\\b");
    private static final Set<String> STOPWORDS = Set.of(
            "this", "that", "with", "from", "have", "were", "when", "what", "your", "their",
            "about", "would", "could", "should", "they", "them", "then", "than", "here", "there",
            "into", "over", "after", "before", "just", "more", "some", "very", "also", "been",
            "will", "http", "https", "twitter", "post", "public", "profile", "status"
    );

    private final TrendvexProperties properties;
    private final XDataService xDataService;
    private final GeminiAiProvider geminiAiProvider;
    private final GrokAiProvider grokAiProvider;
    private final GrokClientService grokClientService;
    private final XImportedPostRepository postRepo;
    private final XCompetitorRepository competitorRepo;
    private final ManualResearchImportRepository researchRepo;
    private final ProviderUsageRecordRepository usageRepo;
    private final AnalysisRecordRepository analysisRecordRepo;
    private final ObjectMapper objectMapper;

    public XIntelligencePlatformService(
            TrendvexProperties properties,
            XDataService xDataService,
            GeminiAiProvider geminiAiProvider,
            GrokAiProvider grokAiProvider,
            GrokClientService grokClientService,
            XImportedPostRepository postRepo,
            XCompetitorRepository competitorRepo,
            ManualResearchImportRepository researchRepo,
            ProviderUsageRecordRepository usageRepo,
            AnalysisRecordRepository analysisRecordRepo,
            ObjectMapper objectMapper
    ) {
        this.properties = properties;
        this.xDataService = xDataService;
        this.geminiAiProvider = geminiAiProvider;
        this.grokAiProvider = grokAiProvider;
        this.grokClientService = grokClientService;
        this.postRepo = postRepo;
        this.competitorRepo = competitorRepo;
        this.researchRepo = researchRepo;
        this.usageRepo = usageRepo;
        this.analysisRecordRepo = analysisRecordRepo;
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> getProviderStatus() {
        List<ProviderUsageRecord> recent = usageRepo.findTop50ByOrderByCreatedAtDesc();
        double totalCost = recent.stream().mapToDouble(ProviderUsageRecord::getEstimatedCostUsd).sum();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("free_only_mode", !properties.isXApiAllowBillableReads() && !properties.isGrokAllowBillableApi() && properties.isGeminiFreeOnly());
        out.put("x_data_provider", xDataService.getOperationalStatus());
        out.put("gemini_ai_provider", geminiAiProvider.getStatus());
        out.put("grok_ai_provider", grokAiProvider.getStatus());
        out.put("groq_compat_ready", "GROQ_GSK_DETECTED".equals(grokClientService.detectKeyType()));
        out.put("estimated_total_spend_usd", Math.round(totalCost * 100000.0) / 100000.0);
        out.put("recent_usage", recent.stream().limit(20).map(u -> Map.of(
                "id", u.getId(),
                "provider", u.getProvider(),
                "model", u.getModel() != null ? u.getModel() : "",
                "operation", u.getOperation() != null ? u.getOperation() : "",
                "status", u.getStatus() != null ? u.getStatus() : "",
                "billable_attempt", u.isBillableAttempt(),
                "estimated_cost_usd", u.getEstimatedCostUsd(),
                "cache_hit", u.isCacheHit(),
                "created_at", u.getCreatedAt() != null ? u.getCreatedAt().toString() : ""
        )).toList());
        return out;
    }

    public Map<String, Object> importJsonPosts(List<Map<String, Object>> items, boolean asCompetitor) {
        int imported = 0;
        int duplicates = 0;
        for (Map<String, Object> raw : items) {
            if (raw == null) continue;
            String text = sanitize(str(raw.get("text")));
            if (text.isBlank()) continue;
            String id = str(raw.get("post_id"));
            if (id.isBlank()) id = str(raw.get("id"));
            if (id.isBlank()) id = "IMP-" + Integer.toHexString(text.hashCode());
            if (postRepo.existsById(id)) {
                duplicates++;
                continue;
            }
            String handle = str(raw.get("handle")).replaceFirst("^@", "");
            if (handle.isBlank()) handle = str(raw.get("account_handle")).replaceFirst("^@", "");
            if (handle.isBlank()) handle = "imported_user";

            XImportedPost post = new XImportedPost();
            post.setPostId(id);
            post.setAccountHandle(handle);
            post.setAuthorName(firstNonBlank(str(raw.get("author")), str(raw.get("author_name")), "@" + handle));
            post.setText(text.length() > 1950 ? text.substring(0, 1950) : text);
            post.setPostUrl(firstNonBlank(str(raw.get("url")), "https://x.com/" + handle + "/status/" + id));
            post.setPublishedAt(blankToNull(firstNonBlank(str(raw.get("published_at")), str(raw.get("date")))));
            post.setLikes(toLong(raw.get("likes")));
            post.setReplies(toLong(raw.get("replies")));
            post.setReposts(toLong(raw.get("reposts")));
            post.setQuotes(toLong(raw.get("quotes")));
            post.setImpressions(toLong(raw.get("impressions")));
            post.setFollowers(toLong(raw.get("followers")));
            List<String> tags = extractHashtags(text);
            post.setHashtagsJson(toJson(tags));
            post.setSentiment(classifySentiment(text));
            post.setCategory(classifyCategory(text, tags));
            post.setProvenance("USER_IMPORTED");
            post.setSourceProvider("JSON_IMPORT");
            post.setCompetitor(asCompetitor);
            post.setRetrievedAt(Instant.now());
            postRepo.save(post);
            imported++;
        }
        return Map.of("imported", imported, "duplicates_skipped", duplicates, "provenance", "USER_IMPORTED");
    }

    public Map<String, Object> importCsvPosts(String csvText, boolean asCompetitor) {
        if (csvText == null || csvText.isBlank()) {
            return Map.of("imported", 0, "duplicates_skipped", 0, "error", "CSV content is empty.");
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        try (CSVParser parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).setIgnoreHeaderCase(true).setTrim(true).build()
                .parse(new StringReader(csvText))) {
            for (CSVRecord rec : parser) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("post_id", getCsv(rec, "post_id", "id"));
                row.put("handle", getCsv(rec, "handle", "username", "account_handle"));
                row.put("author", getCsv(rec, "author", "author_name", "name"));
                row.put("text", getCsv(rec, "text", "content", "post"));
                row.put("date", getCsv(rec, "date", "published_at", "created_at"));
                row.put("url", getCsv(rec, "url", "link"));
                row.put("likes", parseLongOrNull(getCsv(rec, "likes", "like_count")));
                row.put("replies", parseLongOrNull(getCsv(rec, "replies", "reply_count")));
                row.put("reposts", parseLongOrNull(getCsv(rec, "reposts", "retweets", "retweet_count")));
                row.put("quotes", parseLongOrNull(getCsv(rec, "quotes", "quote_count")));
                row.put("impressions", parseLongOrNull(getCsv(rec, "impressions", "views")));
                row.put("followers", parseLongOrNull(getCsv(rec, "followers", "followers_count")));
                rows.add(row);
            }
        } catch (Exception e) {
            return Map.of("imported", 0, "duplicates_skipped", 0, "error", "Invalid CSV format: " + e.getMessage());
        }
        return importJsonPosts(rows, asCompetitor);
    }

    public ManualResearchImport importManualGrokResearch(String topic, String summary, List<String> urls, String sourceLabel) {
        ManualResearchImport entry = new ManualResearchImport();
        entry.setId("RES-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        entry.setSourceLabel(firstNonBlank(sourceLabel, "GROK_MANUAL_IMPORT"));
        entry.setTopic(sanitize(firstNonBlank(topic, "X Topic Research")));
        String cleanSum = sanitize(summary);
        entry.setSummary(cleanSum.length() > 3950 ? cleanSum.substring(0, 3950) : cleanSum);
        entry.setSourceUrlsJson(toJson(urls != null ? urls : List.of()));
        entry.setProvenance("USER_IMPORTED");
        entry.setImportedAt(Instant.now());
        return researchRepo.save(entry);
    }

    public List<ManualResearchImport> listManualResearch() {
        return researchRepo.findAllByOrderByImportedAtDesc();
    }

    public XCompetitor addCompetitor(String handle, String displayName, String notes) {
        return addCompetitorForUser(handle, displayName, notes, null);
    }

    public XCompetitor addCompetitorForUser(String handle, String displayName, String notes, String ownerUserId) {
        String clean = handle.trim().replaceFirst("^@", "");
        XCompetitor existing = competitorRepo.findById(clean).orElse(null);
        if (existing != null && existing.getOwnerUserId() != null && ownerUserId != null
                && !existing.getOwnerUserId().equals(ownerUserId)) {
            throw new com.trendvex.backend.exception.ApiException(
                    org.springframework.http.HttpStatus.FORBIDDEN,
                    "You do not have permission to modify another user's competitor record."
            );
        }
        XCompetitor c = existing != null ? existing : new XCompetitor();
        c.setHandle(clean);
        c.setDisplayName(firstNonBlank(displayName, "@" + clean));
        c.setNotes(sanitize(notes));
        c.setOwnerUserId(ownerUserId);
        c.setAddedAt(Instant.now());
        return competitorRepo.save(c);
    }

    public List<Map<String, Object>> listCompetitorComparisons() {
        return listCompetitorComparisonsForUser(null, true);
    }

    public List<Map<String, Object>> listCompetitorComparisonsForUser(String ownerUserId, boolean isAdmin) {
        List<XCompetitor> competitors = competitorRepo.findAllByOrderByAddedAtDesc().stream()
                .filter(c -> isAdmin || ownerUserId == null || c.getOwnerUserId() == null || ownerUserId.equals(c.getOwnerUserId()))
                .toList();
        List<Map<String, Object>> allPosts = getAllUnifiedPosts();
        List<Map<String, Object>> out = new ArrayList<>();
        for (XCompetitor c : competitors) {
            List<Map<String, Object>> matches = allPosts.stream()
                    .filter(p -> c.getHandle().equalsIgnoreCase(str(p.get("handle"))))
                    .toList();
            Set<String> tags = new LinkedHashSet<>();
            Map<String, Integer> cats = new LinkedHashMap<>();
            long likesSum = 0; int likesCnt = 0;
            for (Map<String, Object> m : matches) {
                if (m.get("hashtags") instanceof List<?> hl) hl.forEach(h -> tags.add(String.valueOf(h)));
                cats.merge(str(m.get("category")), 1, Integer::sum);
                Long lk = toLong(m.get("likes"));
                if (lk != null) { likesSum += lk; likesCnt++; }
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("handle", c.getHandle());
            row.put("display_name", c.getDisplayName());
            row.put("notes", c.getNotes());
            row.put("posts_retrieved", matches.size());
            row.put("top_hashtags", new ArrayList<>(tags).stream().limit(5).toList());
            row.put("categories", cats);
            row.put("avg_likes", likesCnt > 0 ? Math.round((likesSum / (double) likesCnt) * 100.0) / 100.0 : null);
            row.put("follower_growth", "Unavailable (requires periodic snapshots)");
            row.put("added_at", c.getAddedAt() != null ? c.getAddedAt().toString() : "");
            out.add(row);
        }
        return out;
    }

    public void deleteCompetitor(String handle) {
        String clean = handle.trim().replaceFirst("^@", "");
        competitorRepo.deleteById(clean);
    }

    public void deleteCompetitorForUser(String handle, String ownerUserId, boolean isAdmin) {
        String clean = handle.trim().replaceFirst("^@", "");
        XCompetitor existing = competitorRepo.findById(clean).orElse(null);
        if (existing == null) return;
        if (!isAdmin && existing.getOwnerUserId() != null && !existing.getOwnerUserId().equals(ownerUserId)) {
            throw new com.trendvex.backend.exception.ApiException(
                    org.springframework.http.HttpStatus.FORBIDDEN,
                    "You do not have permission to delete another user's competitor record."
            );
        }
        competitorRepo.deleteById(clean);
    }

    public List<Map<String, Object>> getAllUnifiedPosts() {
        Map<String, Map<String, Object>> byId = new LinkedHashMap<>();

        // 1. User-imported & stored X posts
        for (XImportedPost p : postRepo.findAllByOrderByRetrievedAtDesc()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("post_id", p.getPostId());
            row.put("handle", p.getAccountHandle());
            row.put("author", p.getAuthorName());
            row.put("text", p.getText());
            row.put("url", p.getPostUrl());
            row.put("published_at", p.getPublishedAt());
            row.put("likes", p.getLikes());
            row.put("replies", p.getReplies());
            row.put("reposts", p.getReposts());
            row.put("quotes", p.getQuotes());
            row.put("impressions", p.getImpressions());
            row.put("followers", p.getFollowers());
            row.put("hashtags", parseList(p.getHashtagsJson()));
            row.put("sentiment", p.getSentiment() != null ? p.getSentiment() : classifySentiment(p.getText()));
            row.put("category", p.getCategory() != null ? p.getCategory() : classifyCategory(p.getText(), parseList(p.getHashtagsJson())));
            row.put("provenance", p.getProvenance());
            row.put("source_provider", p.getSourceProvider());
            row.put("retrieved_at", p.getRetrievedAt() != null ? p.getRetrievedAt().toString() : "");
            byId.put(p.getPostId(), row);
        }

        // 2. Previously retrieved X AnalysisRecords (deduplicated by contentId)
        for (AnalysisRecord r : analysisRecordRepo.findAllByOrderByCreatedAtDesc(PageRequest.of(0, 100))) {
            if (!"x".equalsIgnoreCase(r.getPlatform()) || r.isDemo()) continue;
            if ("permission_required".equalsIgnoreCase(r.getRetrievalStatus())
                    && r.getTitle() != null && r.getTitle().toLowerCase().contains("permission required")) continue;
            String id = r.getContentId() != null ? r.getContentId() : r.getId();
            if (byId.containsKey(id)) continue;
            Map<String, Object> raw = parseMap(r.getRawDataJson());
            Map<String, Object> met = parseMap(r.getMetricsJson());
            String text = raw.get("post_text") != null ? String.valueOf(raw.get("post_text")) : str(r.getTitle());
            List<String> tags = extractHashtags(text);
            String handle = raw.get("handle") != null ? String.valueOf(raw.get("handle")) : extractHandle(r.getNormalizedUrl());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("post_id", id);
            row.put("handle", handle);
            row.put("author", firstNonBlank(r.getCreator(), "@" + handle));
            row.put("text", text);
            row.put("url", r.getNormalizedUrl());
            row.put("published_at", r.getPublishedAt());
            row.put("likes", toLong(met.get("likes")));
            row.put("replies", toLong(met.get("replies") != null ? met.get("replies") : met.get("comments")));
            row.put("reposts", toLong(met.get("reposts") != null ? met.get("reposts") : met.get("shares")));
            row.put("quotes", toLong(met.get("quotes")));
            row.put("impressions", toLong(met.get("impressions") != null ? met.get("impressions") : met.get("views")));
            row.put("followers", toLong(met.get("followers") != null ? met.get("followers") : met.get("subscribers")));
            row.put("hashtags", tags);
            row.put("sentiment", classifySentiment(text));
            row.put("category", classifyCategory(text, tags));
            row.put("provenance", "live_success".equalsIgnoreCase(r.getRetrievalStatus()) ? "API_REPORTED" : "PUBLIC_METADATA");
            row.put("source_provider", "live_success".equalsIgnoreCase(r.getRetrievalStatus()) ? "X_API_V2" : "PUBLIC_OEMBED");
            row.put("retrieved_at", r.getCreatedAt() != null ? r.getCreatedAt().toString() : "");
            byId.put(id, row);
        }

        return new ArrayList<>(byId.values());
    }

    public Map<String, Object> buildOverview() {
        List<Map<String, Object>> posts = getAllUnifiedPosts();
        Map<String, Integer> hashtagFreq = new LinkedHashMap<>();
        Map<String, Integer> coPairs = new LinkedHashMap<>();
        Map<String, Integer> keywordFreq = new LinkedHashMap<>();
        Map<String, Integer> sentimentDist = new LinkedHashMap<>();
        Map<String, Integer> categoryDist = new LinkedHashMap<>();
        Map<String, Integer> postsPerDay = new TreeMap<>();

        long likesSum = 0; int likesCnt = 0;
        long repSum = 0; int repCnt = 0;
        long rtSum = 0; int rtCnt = 0;
        long impSum = 0; int impCnt = 0;
        Long latestFollowers = null;

        for (Map<String, Object> p : posts) {
            @SuppressWarnings("unchecked")
            List<String> tags = p.get("hashtags") instanceof List<?> hl ? hl.stream().map(String::valueOf).toList() : List.of();
            for (int i = 0; i < tags.size(); i++) {
                hashtagFreq.merge(tags.get(i), 1, Integer::sum);
                for (int j = i + 1; j < tags.size(); j++) {
                    String pair = tags.get(i).compareTo(tags.get(j)) <= 0
                            ? tags.get(i) + " + " + tags.get(j)
                            : tags.get(j) + " + " + tags.get(i);
                    coPairs.merge(pair, 1, Integer::sum);
                }
            }
            Matcher wm = WORD_RE.matcher(str(p.get("text")).toLowerCase(Locale.ROOT));
            while (wm.find()) {
                if (!STOPWORDS.contains(wm.group())) keywordFreq.merge(wm.group(), 1, Integer::sum);
            }
            sentimentDist.merge(str(p.get("sentiment")), 1, Integer::sum);
            categoryDist.merge(str(p.get("category")), 1, Integer::sum);
            String d = parseDateBucket(str(p.get("published_at")));
            if (d != null) postsPerDay.merge(d, 1, Integer::sum);

            Long lk = toLong(p.get("likes")); if (lk != null) { likesSum += lk; likesCnt++; }
            Long rp = toLong(p.get("replies")); if (rp != null) { repSum += rp; repCnt++; }
            Long rt = toLong(p.get("reposts")); if (rt != null) { rtSum += rt; rtCnt++; }
            Long im = toLong(p.get("impressions")); if (im != null) { impSum += im; impCnt++; }
            Long fl = toLong(p.get("followers")); if (fl != null && latestFollowers == null) latestFollowers = fl;
        }

        Double engRate = (impCnt > 0 && impSum > 0 && (likesCnt > 0 || repCnt > 0 || rtCnt > 0))
                ? Math.round((((likesSum + repSum + rtSum) / (double) impSum) * 100.0) * 100.0) / 100.0
                : null;

        List<Map<String, Object>> observedHashtags = sortChart(hashtagFreq, 12, "hashtag", "count", posts.size());
        List<String> suggestedHashtags = suggestAiHashtags(keywordFreq, hashtagFreq.keySet());

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("generated_at", Instant.now().toString());
        out.put("providers", getProviderStatus());
        out.put("total_posts", posts.size());
        out.put("sample_warning", posts.size() < 5 ? "Limited post sample (" + posts.size() + "). Import more posts or CSV for deeper patterns." : null);
        out.put("performance", Map.of(
                "followers", latestFollowers != null ? latestFollowers : UNAVAILABLE,
                "avg_likes", likesCnt > 0 ? round2((double) likesSum / likesCnt) : UNAVAILABLE,
                "avg_replies", repCnt > 0 ? round2((double) repSum / repCnt) : UNAVAILABLE,
                "avg_reposts", rtCnt > 0 ? round2((double) rtSum / rtCnt) : UNAVAILABLE,
                "avg_impressions", impCnt > 0 ? round2((double) impSum / impCnt) : UNAVAILABLE,
                "engagement_rate", engRate != null ? engRate + "%" : UNAVAILABLE,
                "engagement_formula", engRate != null ? "(Likes + Replies + Reposts) / Impressions x 100" : "Requires impressions denominator"
        ));
        out.put("posts", posts);
        out.put("observed_hashtags", observedHashtags);
        out.put("co_occurring_hashtags", sortChart(coPairs, 8, "pair", "count", posts.size()));
        out.put("ai_suggested_hashtags", suggestedHashtags);
        out.put("keywords", sortChart(keywordFreq, 15, "keyword", "count", posts.size()));
        out.put("sentiment_chart", sortChart(sentimentDist, 8, "sentiment", "count", posts.size()));
        out.put("sentiment_label", "AI-classified sentiment (not an official X statistic)");
        out.put("category_chart", sortChart(categoryDist, 8, "category", "count", posts.size()));
        out.put("posting_frequency", postsPerDay.entrySet().stream().map(e -> Map.of("date", e.getKey(), "posts", e.getValue())).toList());
        out.put("competitors", listCompetitorComparisons());
        out.put("manual_research", listManualResearch().stream().map(r -> Map.of(
                "id", r.getId(),
                "source_label", r.getSourceLabel(),
                "topic", r.getTopic(),
                "summary", r.getSummary(),
                "source_urls", parseList(r.getSourceUrlsJson()),
                "provenance", r.getProvenance(),
                "imported_at", r.getImportedAt() != null ? r.getImportedAt().toString() : ""
        )).toList());
        return out;
    }

    public Map<String, Object> askGrowthAdvisor(String question) {
        Map<String, Object> snapshot = buildOverview();
        String safeQ = sanitize(question);
        List<Map<String, Object>> compactPosts = ((List<Map<String, Object>>) snapshot.get("posts")).stream().limit(12).toList();
        String ctx = toJson(Map.of(
                "total_posts", snapshot.get("total_posts"),
                "observed_hashtags", snapshot.get("observed_hashtags"),
                "keywords", snapshot.get("keywords"),
                "sentiment", snapshot.get("sentiment_chart"),
                "performance", snapshot.get("performance"),
                "sample_posts", compactPosts
        ));

        String sysPrompt = "You are TRENDVEX's X Growth Advisor. Answer strictly from the supplied real dataset. Never fabricate metrics or claim hashtags are trending without evidence. Return JSON: {\"answer\": \"clear plain-English answer\", \"highlights\": [\"bullet 1\", \"bullet 2\"], \"data_limitations\": \"one honest line\"}.";
        String userPrompt = "Question: " + safeQ + "\n\nVerified Stored Dataset:\n" + ctx;

        // 1. Primary: Gemini Free-Tier
        GeminiAiProvider.AiResult gemRes = geminiAiProvider.generateStructuredJson("advisor", sysPrompt, userPrompt);
        if (gemRes.success() && gemRes.json() != null) {
            return formatAiResponse("GEMINI", gemRes.model(), gemRes.status(), gemRes.json());
        }

        // 2. Secondary fallback (Groq compat key if configured — never billable Grok unless authorized)
        if ("GROQ_GSK_DETECTED".equals(grokClientService.detectKeyType())) {
            var grRes = grokClientService.reasonWithEvidence(sysPrompt, userPrompt, Map.of(), false, false, 0.05);
            if (grRes.liveSuccess() && grRes.structuredOutput() != null) {
                return formatAiResponse("GROQ_COMPAT", grRes.modelUsed(), grRes.status(), grRes.structuredOutput());
            }
        }

        // 3. Deterministic grounded fallback (always works offline / quota exhausted!)
        return Map.of(
                "provider", "LOCAL_GROUNDED",
                "model", "deterministic-engine",
                "status", gemRes.status(),
                "provenance", "LOCALLY_CALCULATED",
                "answer", "Across your " + snapshot.get("total_posts") + " stored X post(s), you can inspect real wording, hashtags, categories, and AI-classified sentiment right now. Live impressions and likes aren't returned under your current X credentials, so focus on testing concise hooks, questions, and 1–2 relevant hashtags.",
                "highlights", List.of(
                        "Observed hashtags: " + ((List<?>) snapshot.get("observed_hashtags")).size(),
                        "Tracked competitors: " + ((List<?>) snapshot.get("competitors")).size(),
                        "Import a CSV/JSON export anytime to analyse full engagement counts."
                ),
                "data_limitations", "Gemini fallback used (" + gemRes.status() + "). No metrics were fabricated."
        );
    }

    public Map<String, Object> generateContentStrategy(String niche) {
        Map<String, Object> snapshot = buildOverview();
        String focus = sanitize(firstNonBlank(niche, "your X audience"));
        String sysPrompt = "Create a realistic 7-day X content strategy for: " + focus + ". Never promise viral growth. Return JSON: {\"topic_clusters\": [string], \"calendar\": [{\"day\": \"Day 1\", \"format\": string, \"hook\": string, \"outline\": string, \"hashtags\": [string]}], \"general_note\": string}.";
        String userPrompt = "Keywords: " + toJson(snapshot.get("keywords")) + "\nObserved Hashtags: " + toJson(snapshot.get("observed_hashtags"));

        GeminiAiProvider.AiResult gemRes = geminiAiProvider.generateStructuredJson("strategy", sysPrompt, userPrompt);
        if (gemRes.success() && gemRes.json() != null) {
            Map<String, Object> out = new LinkedHashMap<>(gemRes.json());
            out.put("provider", "GEMINI");
            out.put("provenance", "AI_CLASSIFIED");
            return out;
        }
        if ("GROQ_GSK_DETECTED".equals(grokClientService.detectKeyType())) {
            var grRes = grokClientService.reasonWithEvidence(sysPrompt, userPrompt, Map.of(), false, false, 0.05);
            if (grRes.liveSuccess() && grRes.structuredOutput() != null) {
                Map<String, Object> out = new LinkedHashMap<>(grRes.structuredOutput());
                out.put("provider", "GROQ_COMPAT");
                out.put("provenance", "AI_CLASSIFIED");
                return out;
            }
        }

        // Grounded deterministic 7-day calendar fallback
        List<Map<String, Object>> cal = List.of(
                Map.of("day", "Day 1", "format", "Question Post", "hook", "What's one lesson you wish you learned earlier about " + focus + "?", "outline", "Ask 1 short open question to spark replies.", "hashtags", List.of()),
                Map.of("day", "Day 2", "format", "Story / Moment", "hook", "A throwback moment worth remembering in " + focus + ".", "outline", "Share 2 lines of context + attach media.", "hashtags", List.of()),
                Map.of("day", "Day 3", "format", "Quick Tip", "hook", "3 small habits that improve results in " + focus + ":", "outline", "3 crisp bullet points + closing question.", "hashtags", List.of()),
                Map.of("day", "Day 4", "format", "Poll / Debate", "hook", "Quick vote for fans of " + focus + ":", "outline", "Compare two options clearly.", "hashtags", List.of()),
                Map.of("day", "Day 5", "format", "Mini-Thread", "hook", "Here's what actually matters right now in " + focus + " (3-part thread):", "outline", "Hook -> Context -> CTA.", "hashtags", List.of()),
                Map.of("day", "Day 6", "format", "Behind the Scenes", "hook", "How we put together our latest " + focus + " update.", "outline", "Share one real takeaway.", "hashtags", List.of()),
                Map.of("day", "Day 7", "format", "Weekly Recap", "hook", "Top takeaway from this week in " + focus + ".", "outline", "Summarize 1 insight + ask what to cover next.", "hashtags", List.of())
        );
        return Map.of(
                "provider", "LOCAL_GROUNDED",
                "provenance", "AI_CLASSIFIED",
                "topic_clusters", List.of("Community Questions", "Story Highlights", "Educational Tips"),
                "calendar", cal,
                "general_note", "General strategy suggestions — no virality promised. Add GEMINI_API_KEY for customized Gemini free-tier plans."
        );
    }

    public String exportCsv() {
        List<Map<String, Object>> posts = getAllUnifiedPosts();
        StringBuilder sb = new StringBuilder("TRENDVEX X INTELLIGENCE EXPORT\nGenerated At," + Instant.now() + "\n");
        sb.append("Post ID,Handle,Author,Published,Category,Sentiment (AI),Provenance,Likes,Replies,Reposts,Impressions,Text,URL\n");
        for (Map<String, Object> p : posts) {
            sb.append(csv(p.get("post_id"))).append(",")
              .append(csv(p.get("handle"))).append(",")
              .append(csv(p.get("author"))).append(",")
              .append(csv(p.get("published_at") != null ? p.get("published_at") : UNAVAILABLE)).append(",")
              .append(csv(p.get("category"))).append(",")
              .append(csv(p.get("sentiment"))).append(",")
              .append(csv(p.get("provenance"))).append(",")
              .append(csv(p.get("likes") != null ? p.get("likes") : UNAVAILABLE)).append(",")
              .append(csv(p.get("replies") != null ? p.get("replies") : UNAVAILABLE)).append(",")
              .append(csv(p.get("reposts") != null ? p.get("reposts") : UNAVAILABLE)).append(",")
              .append(csv(p.get("impressions") != null ? p.get("impressions") : UNAVAILABLE)).append(",")
              .append(csv(p.get("text"))).append(",")
              .append(csv(p.get("url"))).append("\n");
        }
        return sb.toString();
    }

    public byte[] exportPdf() {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Document doc = new Document(PageSize.LETTER, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, baos);
            doc.open();
            Font h1 = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(15, 23, 42));
            Font body = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(51, 65, 85));
            doc.add(new Paragraph("TRENDVEX — X Intelligence Research Report", h1));
            doc.add(new Paragraph("Generated: " + Instant.now(), body));
            Map<String, Object> ov = buildOverview();
            doc.add(new Paragraph("Total Stored Posts: " + ov.get("total_posts"), body));
            doc.add(new Paragraph("Sentiment Note: AI-classified sentiment, not an official X statistic.", body));
            doc.add(new Paragraph("Missing counters are reported as N/A — never fabricated.", body));
            doc.add(new Paragraph("\nPosts Included:", h1));
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> posts = (List<Map<String, Object>>) ov.get("posts");
            for (Map<String, Object> p : posts.stream().limit(25).toList()) {
                doc.add(new Paragraph("[" + p.get("provenance") + "] @" + p.get("handle") + ": " + p.get("text"), body));
            }
            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            return ("%PDF-1.4\nError: " + e.getMessage()).getBytes(StandardCharsets.UTF_8);
        }
    }

    private Map<String, Object> formatAiResponse(String provider, String model, String status, Map<String, Object> json) {
        Map<String, Object> out = new LinkedHashMap<>(json);
        out.put("provider", provider);
        out.put("model", model);
        out.put("status", status);
        out.put("provenance", "AI_CLASSIFIED");
        return out;
    }

    private String classifySentiment(String text) {
        String l = (text == null ? "" : text).toLowerCase(Locale.ROOT);
        if (l.contains("?")) return "Question";
        if (l.contains("buy") || l.contains("sale") || l.contains("link in bio") || l.contains("discount")) return "Promotional";
        if (l.contains("special") || l.contains("amazing") || l.contains("love") || l.contains("great") || l.contains("win")) return "Positive";
        if (l.contains("worst") || l.contains("bad") || l.contains("hate") || l.contains("broken") || l.contains("fail")) return "Negative";
        if (l.contains("think") || l.contains("opinion") || l.contains("agree")) return "Opinion";
        if (l.contains("reply") || l.contains("discuss") || l.contains("thoughts")) return "Discussion";
        if (l.contains("guide") || l.contains("how to") || l.contains("tips") || l.contains("update")) return "Informational";
        return "Neutral";
    }

    private String classifyCategory(String text, List<String> tags) {
        String l = (text == null ? "" : text).toLowerCase(Locale.ROOT);
        if (l.contains("?")) return "Question";
        if (l.contains("remember") || l.contains("tribute") || l.contains("throwback") || l.contains("special")) return "Story / Highlight";
        if (l.contains("announce") || l.contains("launch") || l.contains("new ")) return "Announcement";
        if (!tags.isEmpty()) return "Tagged Topic";
        return "General Update";
    }

    private List<String> suggestAiHashtags(Map<String, Integer> keywordFreq, Set<String> existing) {
        return keywordFreq.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .map(e -> "#" + Character.toUpperCase(e.getKey().charAt(0)) + e.getKey().substring(1))
                .filter(tag -> existing.stream().noneMatch(ex -> ex.equalsIgnoreCase(tag)))
                .limit(5)
                .toList();
    }

    private List<Map<String, Object>> sortChart(Map<String, Integer> map, int limit, String kName, String vName, int total) {
        return map.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(limit)
                .map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put(kName, e.getKey());
                    m.put(vName, e.getValue());
                    m.put("pct", total > 0 ? Math.round((e.getValue() * 1000.0) / total) / 10.0 : 0.0);
                    return m;
                }).toList();
    }

    private List<String> extractHashtags(String text) {
        Set<String> tags = new LinkedHashSet<>();
        Matcher m = HASHTAG_RE.matcher(text == null ? "" : text);
        while (m.find()) tags.add("#" + m.group(1));
        return new ArrayList<>(tags);
    }

    private String parseDateBucket(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try { return OffsetDateTime.parse(raw).toLocalDate().toString(); } catch (Exception ignored) {}
        try { return Instant.parse(raw).atZone(java.time.ZoneOffset.UTC).toLocalDate().toString(); } catch (Exception ignored) {}
        try { return LocalDate.parse(raw, DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH)).toString(); } catch (Exception ignored) {}
        return null;
    }

    private String extractHandle(String url) {
        if (url == null) return "unknown";
        String c = url.replaceFirst("^https?://(www\\.)?(x|twitter)\\.com/", "");
        int s = c.indexOf('/');
        return s > 0 ? c.substring(0, s) : c;
    }

    private String getCsv(CSVRecord rec, String... cols) {
        for (String c : cols) {
            if (rec.isMapped(c) && rec.get(c) != null && !rec.get(c).isBlank()) return rec.get(c).trim();
        }
        return "";
    }

    private Long parseLongOrNull(String s) {
        if (s == null || s.isBlank()) return null;
        try { return Long.parseLong(s.replaceAll(",", "").trim()); } catch (Exception e) { return null; }
    }

    private Long toLong(Object o) { return o instanceof Number n ? n.longValue() : null; }
    private String sanitize(String s) { return geminiAiProvider.sanitizeUntrustedText(s); }
    private String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }
    private String blankToNull(String s) { return s == null || s.isBlank() ? null : s; }
    private String firstNonBlank(String... vals) { for (String v : vals) if (v != null && !v.isBlank()) return v; return ""; }
    private double round2(double v) { return Math.round(v * 100.0) / 100.0; }
    private String csv(Object o) { return "\"" + (o == null ? "" : String.valueOf(o).replace("\"", "\"\"")) + "\""; }

    private String toJson(Object o) {
        try { return objectMapper.writeValueAsString(o); } catch (Exception e) { return "[]"; }
    }
    private List<String> parseList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); } catch (Exception e) { return List.of(); }
    }
    private Map<String, Object> parseMap(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); } catch (Exception e) { return Map.of(); }
    }
}
