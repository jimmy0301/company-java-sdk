package com.company.sdk.azuredevops;

import com.company.sdk.http.HttpClient;
import com.company.sdk.http.HttpRequest;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/** Builds authenticated GET requests for the Azure DevOps REST API. Package-private plumbing. */
final class AzureDevOpsHttp {

    private final HttpClient http;
    private final AzureDevOpsConfig config;
    private final String authorization;

    AzureDevOpsHttp(HttpClient http, AzureDevOpsConfig config) {
        this.http = http;
        this.config = config;
        this.authorization = "Basic "
                + Base64.getEncoder().encodeToString((":" + config.pat()).getBytes(StandardCharsets.UTF_8));
    }

    /** Percent-encodes one path segment (spaces become %20, not +). */
    static String seg(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    /** Ordered, null-skipping query parameter map. */
    static Map<String, String> query(Object... keyValues) {
        Map<String, String> q = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            if (keyValues[i + 1] != null) {
                q.put((String) keyValues[i], String.valueOf(keyValues[i + 1]));
            }
        }
        return q;
    }

    <T> T json(String path, Map<String, String> query, Class<T> type) {
        return http.execute(request(config.baseUrl(), path, query, "application/json"), type)
                .body();
    }

    /** GET with an explicit api-version (preview endpoints such as work item comments). */
    <T> T json(String path, Map<String, String> query, Class<T> type, String apiVersion) {
        return http.execute(request(config.baseUrl(), path, query, "application/json", apiVersion), type)
                .body();
    }

    /** POST a JSON body. This is the only write path in the module. */
    <T> T postJson(String path, Object body, Class<T> type) {
        HttpRequest base = request(config.baseUrl(), path, Map.of(), "application/json", config.apiVersion());
        HttpRequest post = HttpRequest.builder("POST", base.url())
                .header("Authorization", authorization)
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .query("api-version", config.apiVersion())
                .body(http.jsonCodec().toJson(body))
                .build();
        return http.execute(post, type).body();
    }

    <T> T releaseJson(String path, Map<String, String> query, Class<T> type) {
        return http.execute(request(config.releaseBaseUrl(), path, query, "application/json"), type)
                .body();
    }

    byte[] bytes(String path, Map<String, String> query) {
        return http.execute(request(config.baseUrl(), path, query, "application/octet-stream"), byte[].class)
                .body();
    }

    String text(String path, Map<String, String> query) {
        return http.execute(request(config.baseUrl(), path, query, "text/plain"), String.class)
                .body();
    }

    private HttpRequest request(String base, String path, Map<String, String> query, String accept) {
        return request(base, path, query, accept, config.apiVersion());
    }

    private HttpRequest request(String base, String path, Map<String, String> query, String accept, String apiVersion) {
        String url = base + "/" + seg(config.organization()) + "/" + seg(config.project()) + "/_apis" + path;
        HttpRequest.Builder b = HttpRequest.get(url)
                .header("Authorization", authorization)
                .header("Accept", accept)
                .query("api-version", apiVersion);
        query.forEach(b::query);
        return b.build();
    }
}
