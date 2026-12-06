package com.company.sdk.http;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Immutable HTTP request. Build with {@link #builder(String, String)} or the static shortcuts. */
public record HttpRequest(
        String method,
        String url,
        Map<String, List<String>> headers,
        Map<String, List<String>> query,
        byte[] body,
        Duration responseTimeout) {

    public HttpRequest {
        Objects.requireNonNull(method, "method");
        Objects.requireNonNull(url, "url");
        headers = copy(headers);
        query = copy(query);
    }

    private static Map<String, List<String>> copy(Map<String, List<String>> src) {
        Map<String, List<String>> out = new LinkedHashMap<>();
        src.forEach((k, v) -> out.put(k, List.copyOf(v)));
        return java.util.Collections.unmodifiableMap(out);
    }

    public static Builder builder(String method, String url) {
        return new Builder(method, url);
    }

    public static Builder get(String url) {
        return builder("GET", url);
    }

    public static Builder post(String url) {
        return builder("POST", url);
    }

    public static Builder put(String url) {
        return builder("PUT", url);
    }

    public static Builder patch(String url) {
        return builder("PATCH", url);
    }

    public static Builder delete(String url) {
        return builder("DELETE", url);
    }

    /** Returns a copy with an additional header value (used by interceptors). */
    public HttpRequest withHeader(String name, String value) {
        return toBuilder().header(name, value).build();
    }

    public Builder toBuilder() {
        Builder b = new Builder(method, url);
        headers.forEach((k, vs) -> vs.forEach(v -> b.header(k, v)));
        query.forEach((k, vs) -> vs.forEach(v -> b.query(k, v)));
        b.body = body;
        b.responseTimeout = responseTimeout;
        return b;
    }

    public static final class Builder {
        private final String method;
        private final String url;
        private final Map<String, List<String>> headers = new LinkedHashMap<>();
        private final Map<String, List<String>> query = new LinkedHashMap<>();
        private byte[] body;
        private Duration responseTimeout;

        private Builder(String method, String url) {
            this.method = method;
            this.url = url;
        }

        /** Adds a header value; repeated names accumulate. */
        public Builder header(String name, String value) {
            headers.computeIfAbsent(name, k -> new ArrayList<>()).add(value);
            return this;
        }

        /** Adds a query parameter; repeated names accumulate (multi-value). */
        public Builder query(String name, String value) {
            query.computeIfAbsent(name, k -> new ArrayList<>()).add(value);
            return this;
        }

        public Builder body(byte[] body) {
            this.body = body;
            return this;
        }

        public Builder body(String body) {
            this.body = body == null ? null : body.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            return this;
        }

        /** Overrides the client-wide response timeout for this request. */
        public Builder responseTimeout(Duration timeout) {
            this.responseTimeout = timeout;
            return this;
        }

        public HttpRequest build() {
            return new HttpRequest(method, url, headers, query, body, responseTimeout);
        }
    }
}
