package com.company.sdk.http;

import com.company.sdk.core.ErrorCode;
import com.company.sdk.core.ErrorType;

/** Error codes raised by the HTTP client, each with a safe default message. */
public enum HttpErrorCode implements ErrorCode {
    HTTP_BAD_GATEWAY(ErrorType.UPSTREAM_ERROR, "Downstream service communication failed"),
    HTTP_SERVICE_UNAVAILABLE(ErrorType.SERVICE_UNAVAILABLE, "Downstream service is unavailable"),
    HTTP_GATEWAY_TIMEOUT(ErrorType.UPSTREAM_TIMEOUT, "Downstream service request timed out"),
    HTTP_STATUS_ERROR(ErrorType.UPSTREAM_ERROR, "Downstream service returned an error"),
    HTTP_CONNECTION_FAILED(ErrorType.UPSTREAM_ERROR, "Unable to connect to downstream service"),
    HTTP_INTERRUPTED(ErrorType.INTERNAL, "HTTP request was interrupted"),
    HTTP_TIMEOUT(ErrorType.UPSTREAM_TIMEOUT, "Downstream service request timed out"),
    HTTP_CONNECTION_POOL_TIMEOUT(ErrorType.SERVICE_UNAVAILABLE, "HTTP client connection pool exhausted"),
    HTTP_TLS_ERROR(ErrorType.UPSTREAM_ERROR, "Secure connection failed"),
    HTTP_REQUEST_SERIALIZATION_FAILED(ErrorType.INTERNAL, "Failed to build HTTP request"),
    HTTP_INVALID_URL(ErrorType.INTERNAL, "Failed to build HTTP request"),
    HTTP_RESPONSE_DESERIALIZATION_FAILED(ErrorType.UPSTREAM_ERROR, "Failed to deserialize HTTP response");

    private final ErrorType type;
    private final String defaultMessage;

    HttpErrorCode(ErrorType type, String defaultMessage) {
        this.type = type;
        this.defaultMessage = defaultMessage;
    }

    @Override
    public String code() {
        return name();
    }

    @Override
    public String defaultMessage() {
        return defaultMessage;
    }

    @Override
    public ErrorType type() {
        return type;
    }
}
