package com.company.sdk.http;

import java.nio.charset.StandardCharsets;

/** Thrown for non-2xx responses. Keeps the full response, since internal APIs often put error codes in the body. */
public class HttpStatusException extends HttpClientException {

    private final transient HttpResponse<byte[]> response;

    public HttpStatusException(HttpResponse<byte[]> response) {
        super("HTTP " + response.statusCode());
        this.response = response;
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
}
