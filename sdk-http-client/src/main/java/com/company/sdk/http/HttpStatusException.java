package com.company.sdk.http;

import java.nio.charset.StandardCharsets;

/** Downstream answered with a non-2xx status. Keeps the full response; its body is never exposed to API consumers. */
public class HttpStatusException extends HttpClientException {

    private final transient HttpResponse<byte[]> response;
    private final String requestDescription;

    public HttpStatusException(HttpResponse<byte[]> response) {
        this(response, "HTTP " + response.statusCode(), null);
    }

    HttpStatusException(HttpResponse<byte[]> response, String requestDescription, String customUserMessage) {
        super(
                codeFor(response.statusCode()),
                requestDescription + " returned HTTP " + response.statusCode(),
                customUserMessage,
                response.statusCode(),
                null);
        this.response = response;
        this.requestDescription = requestDescription;
    }

    private static HttpErrorCode codeFor(int status) {
        return switch (status) {
            case 502 -> HttpErrorCode.HTTP_BAD_GATEWAY;
            case 503 -> HttpErrorCode.HTTP_SERVICE_UNAVAILABLE;
            case 504 -> HttpErrorCode.HTTP_GATEWAY_TIMEOUT;
            default -> HttpErrorCode.HTTP_STATUS_ERROR;
        };
    }

    public int statusCode() {
        return response.statusCode();
    }

    public HttpResponse<byte[]> response() {
        return response;
    }

    public String bodyAsString() {
        return response.body() == null ? "" : new String(response.body(), StandardCharsets.UTF_8);
    }

    @Override
    HttpClientException withUserMessage(String customUserMessage) {
        return new HttpStatusException(response, requestDescription, customUserMessage);
    }
}
