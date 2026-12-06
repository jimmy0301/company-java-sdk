package com.company.sdk.http;

/** Thrown when a connect, connection-request or response timeout expires. */
public class HttpTimeoutException extends HttpClientException {

    public HttpTimeoutException(String message, Throwable cause) {
        super(message, cause);
    }
}
