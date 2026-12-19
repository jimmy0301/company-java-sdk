package com.company.sdk.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Puts a trace id into the MDC for the whole request and echoes it in a response header, so logs and the
 * {@code traceId} of error responses line up. If the MDC already holds a value for the key (set by a tracing
 * library) it is kept. Otherwise the id comes from the request header when it looks safe, else a new UUID.
 * Runs before Spring Security so rejected requests get an id too.
 */
public class TraceIdFilter extends OncePerRequestFilter implements Ordered {

    public static final int ORDER = Ordered.HIGHEST_PRECEDENCE + 10;

    /** Ids from callers are untrusted: letters, digits, dot, dash, underscore, up to 64 characters. */
    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");

    private final String mdcKey;
    private final String headerName;

    public TraceIdFilter(String mdcKey, String headerName) {
        this.mdcKey = mdcKey;
        this.headerName = headerName;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String existing = MDC.get(mdcKey);
        String traceId = existing != null ? existing : resolve(request.getHeader(headerName));
        if (existing == null) {
            MDC.put(mdcKey, traceId);
        }
        response.setHeader(headerName, traceId);
        try {
            chain.doFilter(request, response);
        } finally {
            if (existing == null) {
                MDC.remove(mdcKey);
            }
        }
    }

    private static String resolve(String incoming) {
        return incoming != null && SAFE_ID.matcher(incoming).matches() ? incoming : UUID.randomUUID().toString();
    }

    @Override
    public int getOrder() {
        return ORDER;
    }
}
