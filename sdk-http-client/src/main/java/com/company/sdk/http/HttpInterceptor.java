package com.company.sdk.http;

/** Hook around every request. Interceptors run in registration order; {@code afterResponse} runs in reverse. */
public interface HttpInterceptor {

    /** May return a modified copy of the request (e.g. add a correlation header). */
    default HttpRequest beforeRequest(HttpRequest request) {
        return request;
    }

    /** Called for every response received, including non-2xx, before status mapping. */
    default void afterResponse(HttpRequest request, HttpResponse<byte[]> response, long elapsedMillis) {}

    /** Called when the request failed without a response. */
    default void onError(HttpRequest request, RuntimeException error, long elapsedMillis) {}
}
