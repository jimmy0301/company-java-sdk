package com.company.sdk.http;

/** Thrown when a request cannot be completed (connection failure, DNS, I/O, interruption). */
public class HttpClientException extends RuntimeException {

    public HttpClientException(String message) {
        super(message);
    }

    public HttpClientException(String message, Throwable cause) {
        super(message, cause);
    }
}
