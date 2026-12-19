package com.company.sdk.http;

import java.io.Closeable;
import java.nio.charset.StandardCharsets;

/**
 * Synchronous HTTP client. Non-2xx responses throw {@link HttpStatusException}; other failures throw a
 * subclass of {@link HttpClientException}. Request bodies may be {@code String}, {@code byte[]} or any object (sent as JSON);
 * response types may be {@code String}, {@code byte[]}, {@code Void} or any JSON-deserializable DTO.
 */
public interface HttpClient extends Closeable {

    /** Low-level entry point; the convenience methods below build on it. */
    default <T> HttpResponse<T> execute(HttpRequest request, Class<T> responseType) {
        return execute(request, responseType, null);
    }

    /**
     * Like {@link #execute(HttpRequest, Class)}, but any {@link HttpClientException} carries {@code customErrorMessage}
     * as its user message. The message never changes the error code or the status our API returns.
     */
    <T> HttpResponse<T> execute(HttpRequest request, Class<T> responseType, String customErrorMessage);

    /** Codec used to turn non-String/byte[] request bodies and DTO response types to and from JSON. */
    JsonCodec jsonCodec();

    default <T> HttpResponse<T> get(String url, Class<T> responseType) {
        return execute(HttpRequest.get(url).build(), responseType);
    }

    default <T> HttpResponse<T> post(String url, Object body, Class<T> responseType) {
        return execute(withBody(HttpRequest.post(url), body, jsonCodec()), responseType);
    }

    default <T> HttpResponse<T> put(String url, Object body, Class<T> responseType) {
        return execute(withBody(HttpRequest.put(url), body, jsonCodec()), responseType);
    }

    default <T> HttpResponse<T> patch(String url, Object body, Class<T> responseType) {
        return execute(withBody(HttpRequest.patch(url), body, jsonCodec()), responseType);
    }

    default HttpResponse<Void> delete(String url) {
        return execute(HttpRequest.delete(url).build(), Void.class);
    }

    @Override
    void close();

    private static HttpRequest withBody(HttpRequest.Builder builder, Object body, JsonCodec codec) {
        if (body instanceof String s) {
            builder.body(s.getBytes(StandardCharsets.UTF_8));
        } else if (body instanceof byte[] bytes) {
            builder.body(bytes);
        } else if (body != null) {
            builder.header("Content-Type", "application/json")
                    .body(codec.toJson(body).getBytes(StandardCharsets.UTF_8));
        }
        return builder.build();
    }
}
