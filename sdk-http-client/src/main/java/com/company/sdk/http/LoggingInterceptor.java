package com.company.sdk.http;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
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

    private static final String SENSITIVE =
            "password|passwd|pwd|secret|client_?secret|token|access_?token|refresh_?token|id_?token|api_?key|apikey|authorization|pat|credentials?";

    private final boolean logRequestBody;
    private final int maxBodyChars;
    private final Pattern jsonField;
    private final Pattern formField;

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
        StringBuilder names = new StringBuilder(SENSITIVE);
        if (extraMaskedFields != null) {
            for (String f : extraMaskedFields) {
                if (f != null && !f.isBlank()) {
                    names.append('|').append(Pattern.quote(f.strip()));
                }
            }
        }
        this.jsonField = Pattern.compile(
                "(\"(?:" + names + ")\"\\s*:\\s*)\"(?:[^\"\\\\]|\\\\.)*\"", Pattern.CASE_INSENSITIVE);
        this.formField = Pattern.compile("((?:^|&)(?:" + names + ")=)[^&]*", Pattern.CASE_INSENSITIVE);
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
                List<String> values = e.getValue();
                String v = values.isEmpty() ? "" : values.get(0).toLowerCase(Locale.ROOT);
                return v.contains("json") || v.contains("xml") || v.startsWith("text/")
                        || v.contains("x-www-form-urlencoded");
            }
        }
        return false;
    }

    String redact(String text) {
        String r = jsonField.matcher(text).replaceAll("$1\"***\"");
        return formField.matcher(r).replaceAll("$1***");
    }
}
