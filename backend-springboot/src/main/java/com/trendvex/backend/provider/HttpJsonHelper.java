package com.trendvex.backend.provider;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class HttpJsonHelper {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public HttpJsonHelper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public record HttpResult(int statusCode, String body, Map<String, Object> json) {
    }

    public record HttpResultWithHeaders(int statusCode, String body, Map<String, Object> json, Map<String, String> headers) {
    }

    public HttpResult get(String baseUrl, Map<String, String> queryParams, Map<String, String> headers, Duration timeout)
            throws Exception {
        HttpResultWithHeaders full = getWithHeaders(baseUrl, queryParams, headers, timeout);
        return new HttpResult(full.statusCode(), full.body(), full.json());
    }

    public HttpResultWithHeaders getWithHeaders(String baseUrl, Map<String, String> queryParams, Map<String, String> headers, Duration timeout)
            throws Exception {
        String fullUrl = buildUrl(baseUrl, queryParams);
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(fullUrl))
                .timeout(timeout)
                .GET();
        if (headers != null) {
            headers.forEach(builder::header);
        }
        HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        Map<String, String> flatHeaders = new java.util.LinkedHashMap<>();
        response.headers().map().forEach((k, v) -> {
            if (v != null && !v.isEmpty()) {
                flatHeaders.put(k.toLowerCase(java.util.Locale.ROOT), v.get(0));
            }
        });
        return new HttpResultWithHeaders(response.statusCode(), response.body(), tryParseMap(response.body()), flatHeaders);
    }

    public HttpResult postJson(String url, Object payload, Map<String, String> headers, Duration timeout)
            throws Exception {
        String jsonBody = objectMapper.writeValueAsString(payload);
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(timeout)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody));
        if (headers != null) {
            headers.forEach(builder::header);
        }
        HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        return new HttpResult(response.statusCode(), response.body(), tryParseMap(response.body()));
    }

    public String buildUrl(String baseUrl, Map<String, String> queryParams) {
        if (queryParams == null || queryParams.isEmpty()) {
            return baseUrl;
        }
        String qs = queryParams.entrySet().stream()
                .filter(e -> e.getValue() != null)
                .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8)
                        + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
        return qs.isEmpty() ? baseUrl : baseUrl + (baseUrl.contains("?") ? "&" : "?") + qs;
    }

    private Map<String, Object> tryParseMap(String body) {
        if (body == null || body.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(body, new TypeReference<>() {});
        } catch (Exception ignored) {
            return Map.of();
        }
    }
}
