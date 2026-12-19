package com.company.sdk.http.spring;

import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Binds {@code company.sdk.http-client.*}. Defaults mirror {@code HttpClientConfig.defaults()}. */
@Getter
@Setter
@ConfigurationProperties(prefix = "company.sdk.http-client")
public class HttpClientProperties {

    private boolean enabled = true;
    private Duration connectTimeout = Duration.ofSeconds(3);
    private Duration responseTimeout = Duration.ofSeconds(10);
    private Duration connectionRequestTimeout = Duration.ofSeconds(2);
    private int maxConnections = 200;
    private int maxConnectionsPerRoute = 50;
    private int maxRetries = 0;
    private Duration retryBackoff = Duration.ofMillis(200);
    private final Logging logging = new Logging();

    @Getter
    @Setter
    public static class Logging {
        private boolean enabled = true;
        /** Also log request bodies at DEBUG, with sensitive fields masked. Off by default. */
        private boolean requestBody = false;
        /** Longest request body (in characters) that is logged; the rest is cut. */
        private int maxBodyLength = 1024;
        /** Extra field names to mask in logged bodies, on top of the built-in ones (password, token...). */
        private java.util.List<String> maskFields = new java.util.ArrayList<>();
    }
}
