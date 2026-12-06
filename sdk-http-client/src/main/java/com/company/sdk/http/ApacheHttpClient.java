package com.company.sdk.http;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.hc.client5.http.ConnectTimeoutException;
import org.apache.hc.client5.http.classic.methods.HttpUriRequestBase;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.core5.http.ConnectionRequestTimeoutException;
import org.apache.hc.core5.http.Header;
import org.apache.hc.core5.http.io.entity.ByteArrayEntity;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.net.URIBuilder;
import org.apache.hc.core5.util.Timeout;

/**
 * {@link HttpClient} backed by Apache HttpClient 5 (classic, synchronous) with a shared connection pool.
 * No Apache types leak through the public API.
 */
public class ApacheHttpClient implements HttpClient {

    private static final Set<String> IDEMPOTENT = Set.of("GET", "PUT", "DELETE");
    private static final Set<Integer> RETRYABLE_STATUS = Set.of(502, 503, 504);

    private final CloseableHttpClient client;
    private final HttpClientConfig config;
    private final List<HttpInterceptor> interceptors;
    private final JsonCodec jsonCodec;

    public ApacheHttpClient() {
        this(HttpClientConfig.defaults(), List.of());
    }

    public ApacheHttpClient(HttpClientConfig config, List<HttpInterceptor> interceptors) {
        this(config, interceptors, new JacksonJsonCodec());
    }

    public ApacheHttpClient(HttpClientConfig config, List<HttpInterceptor> interceptors, JsonCodec jsonCodec) {
        this.config = config;
        this.jsonCodec = jsonCodec;
        this.interceptors = List.copyOf(interceptors);
        PoolingHttpClientConnectionManager cm = PoolingHttpClientConnectionManagerBuilder.create()
                .setMaxConnTotal(config.maxConnections())
                .setMaxConnPerRoute(config.maxConnectionsPerRoute())
                .setDefaultConnectionConfig(ConnectionConfig.custom()
                        .setConnectTimeout(Timeout.of(config.connectTimeout()))
                        .build())
                .build();
        this.client = HttpClients.custom()
                .setConnectionManager(cm)
                .setDefaultRequestConfig(requestConfig(config.responseTimeout()))
                .disableAutomaticRetries()
                .build();
    }

    private RequestConfig requestConfig(java.time.Duration responseTimeout) {
        return RequestConfig.custom()
                .setConnectionRequestTimeout(Timeout.of(config.connectionRequestTimeout()))
                .setResponseTimeout(Timeout.of(responseTimeout))
                .build();
    }

    @Override
    public JsonCodec jsonCodec() {
        return jsonCodec;
    }

    @Override
    public <T> HttpResponse<T> execute(HttpRequest request, Class<T> responseType) {
        HttpResponse<byte[]> raw = executeRaw(request);
        return new HttpResponse<>(raw.statusCode(), raw.headers(), convert(raw.body(), responseType));
    }

    @SuppressWarnings("unchecked")
    private <T> T convert(byte[] body, Class<T> type) {
        if (type == Void.class || body == null || body.length == 0) {
            return null;
        }
        if (type == byte[].class) {
            return (T) body;
        }
        String text = new String(body, java.nio.charset.StandardCharsets.UTF_8);
        if (type == String.class) {
            return (T) text;
        }
        return jsonCodec.fromJson(text, type);
    }

    private HttpResponse<byte[]> executeRaw(HttpRequest original) {
        HttpRequest request = original;
        for (HttpInterceptor i : interceptors) {
            request = i.beforeRequest(request);
        }
        long start = System.nanoTime();
        HttpResponse<byte[]> response;
        try {
            response = sendWithRetry(request);
        } catch (RuntimeException e) {
            long elapsed = elapsedMillis(start);
            for (int i = interceptors.size() - 1; i >= 0; i--) {
                interceptors.get(i).onError(request, e, elapsed);
            }
            throw e;
        }
        long elapsed = elapsedMillis(start);
        for (int i = interceptors.size() - 1; i >= 0; i--) {
            interceptors.get(i).afterResponse(request, response, elapsed);
        }
        if (!response.isSuccessful()) {
            throw new HttpStatusException(response);
        }
        return response;
    }

    private HttpResponse<byte[]> sendWithRetry(HttpRequest request) {
        int maxAttempts = IDEMPOTENT.contains(request.method()) ? config.maxRetries() + 1 : 1;
        for (int attempt = 1; ; attempt++) {
            try {
                HttpResponse<byte[]> r = sendOnce(request);
                if (attempt < maxAttempts && RETRYABLE_STATUS.contains(r.statusCode())) {
                    backoff(attempt);
                    continue;
                }
                return r;
            } catch (HttpClientException e) {
                if (attempt >= maxAttempts || Thread.currentThread().isInterrupted()) {
                    throw e;
                }
                backoff(attempt);
            }
        }
    }

    private HttpResponse<byte[]> sendOnce(HttpRequest request) {
        HttpUriRequestBase req = new HttpUriRequestBase(request.method(), buildUri(request));
        request.headers().forEach((name, values) -> values.forEach(v -> req.addHeader(name, v)));
        if (request.body() != null) {
            req.setEntity(new ByteArrayEntity(request.body(), null));
        }
        if (request.responseTimeout() != null) {
            req.setConfig(requestConfig(request.responseTimeout()));
        }
        try {
            return client.execute(req, response -> {
                Map<String, List<String>> headers = new LinkedHashMap<>();
                for (Header h : response.getHeaders()) {
                    headers.computeIfAbsent(h.getName(), k -> new ArrayList<>()).add(h.getValue());
                }
                byte[] body =
                        response.getEntity() == null ? new byte[0] : EntityUtils.toByteArray(response.getEntity());
                return new HttpResponse<>(response.getCode(), headers, body);
            });
        } catch (IOException e) {
            String msg = request.method() + " " + request.url() + " failed";
            if (isTimeout(e)) {
                throw new HttpTimeoutException(msg + ": timeout", e);
            }
            throw new HttpClientException(msg, e);
        }
    }

    private static boolean isTimeout(IOException e) {
        return e instanceof SocketTimeoutException
                || e instanceof ConnectTimeoutException
                || e instanceof ConnectionRequestTimeoutException;
    }

    private static URI buildUri(HttpRequest request) {
        try {
            URIBuilder b = new URIBuilder(request.url());
            request.query().forEach((name, values) -> values.forEach(v -> b.addParameter(name, v)));
            return b.build();
        } catch (URISyntaxException e) {
            throw new HttpClientException("Invalid URL: " + request.url(), e);
        }
    }

    private void backoff(int attempt) {
        try {
            Thread.sleep(config.retryBackoff().toMillis() * attempt);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new HttpClientException("interrupted during retry backoff", e);
        }
    }

    private static long elapsedMillis(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }

    @Override
    public void close() {
        try {
            client.close();
        } catch (IOException e) {
            throw new HttpClientException("failed to close client", e);
        }
    }
}
