package com.company.sdk.http;

import java.util.List;
import java.util.Map;

/** Immutable HTTP response with a typed body ({@code Void} responses have a {@code null} body). */
public record HttpResponse<T>(int statusCode, Map<String, List<String>> headers, T body) {

    public HttpResponse {
        headers = Map.copyOf(headers);
    }

    public boolean isSuccessful() {
        return statusCode >= 200 && statusCode < 300;
    }

    /** First value of a header, matched case-insensitively, or {@code null}. */
    public String header(String name) {
        return headers.entrySet().stream()
                .filter(e -> e.getKey() != null && e.getKey().equalsIgnoreCase(name))
                .flatMap(e -> e.getValue().stream())
                .findFirst()
                .orElse(null);
    }
}
