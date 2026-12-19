package com.company.sdk.web.spring;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Binds {@code company.sdk.web.*}. */
@Getter
@Setter
@ConfigurationProperties(prefix = "company.sdk.web")
public class WebProperties {

    private boolean enabled = true;

    /** MDC key holding the trace id that is copied into error responses. */
    private String traceIdKey = "traceId";

    private final TraceIdFilter traceIdFilter = new TraceIdFilter();
    private final RequestLogging requestLogging = new RequestLogging();

    @Getter
    @Setter
    public static class TraceIdFilter {
        /** Put a trace id into the MDC for every request (and echo it in a response header). */
        private boolean enabled = true;
        /** Request and response header carrying the trace id. */
        private String header = "X-Trace-Id";
    }

    @Getter
    @Setter
    public static class RequestLogging {
        /** Log one INFO line per request: method, path, status, time. */
        private boolean enabled = true;
        /** Also log request bodies at DEBUG, with sensitive fields masked. */
        private boolean body = false;
        private int maxBodyLength = 1024;
        /** Extra field names to mask, besides the built-in ones. */
        private java.util.List<String> maskFields = new java.util.ArrayList<>();
        /** Ant-style paths that are not logged. */
        private java.util.List<String> excludePaths = new java.util.ArrayList<>(java.util.List.of("/actuator/**"));
    }
}
