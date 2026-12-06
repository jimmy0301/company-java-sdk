package com.company.sdk.http;

import java.time.Duration;

/**
 * Settings for {@link ApacheHttpClient}. Retry is off by default ({@code maxRetries = 0}); when enabled it only
 * applies to idempotent methods (GET, PUT, DELETE) and 502/503/504 responses or I/O errors.
 */
public record HttpClientConfig(
        Duration connectTimeout,
        Duration responseTimeout,
        Duration connectionRequestTimeout,
        int maxConnections,
        int maxConnectionsPerRoute,
        int maxRetries,
        Duration retryBackoff) {

    public HttpClientConfig {
        if (maxRetries < 0) {
            throw new IllegalArgumentException("maxRetries must be >= 0");
        }
        if (maxConnections < 1 || maxConnectionsPerRoute < 1) {
            throw new IllegalArgumentException("connection limits must be >= 1");
        }
    }

    public static HttpClientConfig defaults() {
        return new HttpClientConfig(
                Duration.ofSeconds(3),
                Duration.ofSeconds(10),
                Duration.ofSeconds(2),
                200,
                50,
                0,
                Duration.ofMillis(200));
    }

    /** Starts from {@link #defaults()}; set only what you want to change. */
    public static Builder builder() {
        return new Builder(defaults());
    }

    public Builder toBuilder() {
        return new Builder(this);
    }

    public static final class Builder {
        private Duration connectTimeout;
        private Duration responseTimeout;
        private Duration connectionRequestTimeout;
        private int maxConnections;
        private int maxConnectionsPerRoute;
        private int maxRetries;
        private Duration retryBackoff;

        private Builder(HttpClientConfig from) {
            this.connectTimeout = from.connectTimeout;
            this.responseTimeout = from.responseTimeout;
            this.connectionRequestTimeout = from.connectionRequestTimeout;
            this.maxConnections = from.maxConnections;
            this.maxConnectionsPerRoute = from.maxConnectionsPerRoute;
            this.maxRetries = from.maxRetries;
            this.retryBackoff = from.retryBackoff;
        }

        public Builder connectTimeout(Duration connectTimeout) {
            this.connectTimeout = connectTimeout;
            return this;
        }

        public Builder responseTimeout(Duration responseTimeout) {
            this.responseTimeout = responseTimeout;
            return this;
        }

        /** How long to wait for a free connection from the pool. */
        public Builder connectionRequestTimeout(Duration connectionRequestTimeout) {
            this.connectionRequestTimeout = connectionRequestTimeout;
            return this;
        }

        public Builder maxConnections(int maxConnections) {
            this.maxConnections = maxConnections;
            return this;
        }

        public Builder maxConnectionsPerRoute(int maxConnectionsPerRoute) {
            this.maxConnectionsPerRoute = maxConnectionsPerRoute;
            return this;
        }

        /** Retries for idempotent methods only; 0 (default) disables retry. */
        public Builder maxRetries(int maxRetries) {
            this.maxRetries = maxRetries;
            return this;
        }

        public Builder retryBackoff(Duration retryBackoff) {
            this.retryBackoff = retryBackoff;
            return this;
        }

        public HttpClientConfig build() {
            return new HttpClientConfig(
                    connectTimeout,
                    responseTimeout,
                    connectionRequestTimeout,
                    maxConnections,
                    maxConnectionsPerRoute,
                    maxRetries,
                    retryBackoff);
        }
    }

    public HttpClientConfig withRetries(int maxRetries, Duration backoff) {
        return new HttpClientConfig(
                connectTimeout,
                responseTimeout,
                connectionRequestTimeout,
                maxConnections,
                maxConnectionsPerRoute,
                maxRetries,
                backoff);
    }
}
