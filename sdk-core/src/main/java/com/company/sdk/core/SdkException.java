package com.company.sdk.core;

import java.util.Objects;

/**
 * Base of every SDK exception. Carries an {@link ErrorCode} and two messages:
 * {@link #getMessage()} is technical (for logs and engineers), {@link #userMessage()} is safe to show to API consumers.
 * Two branches extend it: {@link OutboundException} (calling someone else failed) and {@link ApiException}
 * (our own API reports an error). They deliberately do not inherit from each other.
 */
public abstract class SdkException extends RuntimeException {

    private final transient ErrorCode errorCode;
    private final String userMessage;

    protected SdkException(ErrorCode errorCode, String technicalMessage, String customUserMessage, Throwable cause) {
        super(technicalMessage == null ? Objects.requireNonNull(errorCode, "errorCode").defaultMessage() : technicalMessage, cause);
        this.errorCode = errorCode;
        this.userMessage = customUserMessage == null || customUserMessage.isBlank()
                ? errorCode.defaultMessage()
                : customUserMessage;
    }

    public ErrorCode errorCode() {
        return errorCode;
    }

    /** Message safe to return to API consumers: the custom message if given, else the code's default. */
    public String userMessage() {
        return userMessage;
    }
}
