package com.company.sdk.http;

import com.company.sdk.core.BodyMasker;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Logs method, URL, status and elapsed time. Never logs headers (they carry credentials).
 *
 * <p>Request bodies are logged only when you opt in ({@code logRequestBody = true}), at DEBUG level, for text-like
 * content types, cut to {@code maxBodyChars}. Values of fields with sensitive names (password, token, secret, api key,
 * authorization...) and any names you add are replaced by {@code ***}. That is a name-based safety net, not a guarantee: do not enable it for
 * calls whose bodies hold other sensitive data, and not in production unless you accept that risk.
 */
public class LoggingInterceptor implements HttpInterceptor {

    private static final Logger LOG = LoggerFactory.getLogger(LoggingInterceptor.class);

    static final int DEFAULT_MAX_BODY_CHARS = 1024;

    private final boolean logRequestBody;
    private final int maxBodyChars;
    private final BodyMasker masker;

    public LoggingInterceptor() {
        this(false, DEFAULT_MAX_BODY_CHARS);
    }

    public LoggingInterceptor(boolean logRequestBody, int maxBodyChars) {
        this(logRequestBody, maxBodyChars, List.of());
    }

    /**
     * @param extraMaskedFields field names to mask in addition to the built-in ones (matched case-insensitively and
     *     exactly, not as a substring), e.g. {@code List.of("idNumber", "cardNo")}
     */
    public LoggingInterceptor(boolean logRequestBody, int maxBodyChars, List<String> extraMaskedFields) {
        this.logRequestBody = logRequestBody;
        this.maxBodyChars = Math.max(0, maxBodyChars);
        this.masker = new BodyMasker(extraMaskedFields);
    }

    @Override
    public HttpRequest beforeRequest(HttpRequest request) {
        if (logRequestBody && request.body() != null && LOG.isDebugEnabled()) {
            LOG.debug("{} {} request body: {}", request.method(), request.url(), describeBody(request));
        }
        return request;
    }

    @Override
    public void afterResponse(HttpRequest request, HttpResponse<byte[]> response, long elapsedMillis) {
        LOG.info("{} {} -> {} ({} ms)", request.method(), request.url(), response.statusCode(), elapsedMillis);
    }

    @Override
    public void onError(HttpRequest request, RuntimeException error, long elapsedMillis) {
        LOG.warn("{} {} failed after {} ms: {}", request.method(), request.url(), elapsedMillis, error.toString());
    }

    private String describeBody(HttpRequest request) {
        byte[] body = request.body();
        if (!isTextual(request)) {
            return "[" + body.length + " bytes, content type not logged]";
        }
        String text = redact(new String(body, StandardCharsets.UTF_8));
        if (text.length() > maxBodyChars) {
            return text.substring(0, maxBodyChars) + "... [truncated, " + body.length + " bytes]";
        }
        return text;
    }

    private static boolean isTextual(HttpRequest request) {
        for (var e : request.headers().entrySet()) {
            if (e.getKey().equalsIgnoreCase("Content-Type")) {
                return !e.getValue().isEmpty() && BodyMasker.isTextual(e.getValue().get(0));
            }
        }
        return false;
    }

    String redact(String text) {
        return masker.mask(text);
    }
}
