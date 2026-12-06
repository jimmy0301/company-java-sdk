package com.company.sdk.http;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Logs method, URL, status and elapsed time. Never logs headers or bodies (may contain secrets). */
public class LoggingInterceptor implements HttpInterceptor {

    private static final Logger LOG = LoggerFactory.getLogger(LoggingInterceptor.class);

    @Override
    public void afterResponse(HttpRequest request, HttpResponse<byte[]> response, long elapsedMillis) {
        LOG.info("{} {} -> {} ({} ms)", request.method(), request.url(), response.statusCode(), elapsedMillis);
    }

    @Override
    public void onError(HttpRequest request, RuntimeException error, long elapsedMillis) {
        LOG.warn("{} {} failed after {} ms: {}", request.method(), request.url(), elapsedMillis, error.toString());
    }
}
