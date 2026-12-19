package com.company.sdk.core;

/** A call from this service to another system failed. Describes what happened; it does not pick our HTTP status. */
public abstract class OutboundException extends SdkException {

    private final Integer downstreamStatusCode;

    protected OutboundException(
            ErrorCode errorCode,
            String technicalMessage,
            String customUserMessage,
            Integer downstreamStatusCode,
            Throwable cause) {
        super(errorCode, technicalMessage, customUserMessage, cause);
        this.downstreamStatusCode = downstreamStatusCode;
    }

    /** HTTP status the downstream system answered with, or {@code null} if there was no response. */
    public Integer downstreamStatusCode() {
        return downstreamStatusCode;
    }
}
