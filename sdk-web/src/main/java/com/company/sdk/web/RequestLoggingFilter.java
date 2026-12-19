package com.company.sdk.web;

import com.company.sdk.core.BodyMasker;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;

/**
 * Logs every incoming request once it is done: method, path, status and elapsed time (INFO). Query strings and
 * headers are never logged (they may carry credentials). Request bodies are logged only when enabled, at DEBUG, for
 * text-like content types, cut to a maximum length, with sensitive field values masked by {@link BodyMasker}.
 * The body can only be logged if the application read it, so a request rejected before that has none.
 */
public class RequestLoggingFilter extends OncePerRequestFilter implements Ordered {

    public static final int ORDER = TraceIdFilter.ORDER + 10;

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

    private final boolean logBody;
    private final int maxBodyChars;
    private final BodyMasker masker;
    private final List<String> excludePaths;
    private final AntPathMatcher matcher = new AntPathMatcher();

    public RequestLoggingFilter(boolean logBody, int maxBodyChars, List<String> maskFields, List<String> excludePaths) {
        this.logBody = logBody;
        this.maxBodyChars = Math.max(0, maxBodyChars);
        this.masker = new BodyMasker(maskFields);
        this.excludePaths = excludePaths == null ? List.of() : List.copyOf(excludePaths);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return excludePaths.stream().anyMatch(p -> matcher.match(p, path));
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        boolean captureBody = logBody && BodyMasker.isTextual(request.getContentType());
        HttpServletRequest actual = captureBody ? new ContentCachingRequestWrapper(request, maxBodyChars) : request;
        long start = System.nanoTime();
        boolean failed = true;
        try {
            chain.doFilter(actual, response);
            failed = false;
        } finally {
            long ms = (System.nanoTime() - start) / 1_000_000;
            int status = failed && response.getStatus() < 400 ? 500 : response.getStatus();
            log.info("{} {} -> {} ({} ms)", request.getMethod(), request.getRequestURI(), status, ms);
            if (captureBody && log.isDebugEnabled()) {
                logBody((ContentCachingRequestWrapper) actual);
            }
        }
    }

    private void logBody(ContentCachingRequestWrapper request) {
        byte[] content = request.getContentAsByteArray();
        if (content.length == 0) {
            return;
        }
        String text = masker.mask(new String(content, charsetOf(request)));
        boolean cut = text.length() > maxBodyChars || content.length >= maxBodyChars && request.getContentLengthLong() > content.length;
        if (text.length() > maxBodyChars) {
            text = text.substring(0, maxBodyChars);
        }
        log.debug("{} {} request body: {}{}", request.getMethod(), request.getRequestURI(), text, cut ? "... [truncated]" : "");
    }

    private static Charset charsetOf(HttpServletRequest request) {
        try {
            String name = request.getCharacterEncoding();
            return name == null ? StandardCharsets.UTF_8 : Charset.forName(name);
        } catch (RuntimeException e) {
            return StandardCharsets.UTF_8;
        }
    }

    @Override
    public int getOrder() {
        return ORDER;
    }
}
