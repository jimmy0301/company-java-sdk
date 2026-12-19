package com.company.sdk.core;

/** An error our own API reports to its callers (frontend or other services). Thrown by business code. */
public class ApiException extends SdkException {

    public ApiException(ErrorCode errorCode) {
        this(errorCode, null, null);
    }

    public ApiException(ErrorCode errorCode, String message) {
        this(errorCode, message, null);
    }

    public ApiException(ErrorCode errorCode, String message, Throwable cause) {
        super(errorCode, message, message, cause);
    }

    /** Builds an {@link ApiException} from an ad-hoc code. */
    public ApiException(ErrorType type, String code, String message) {
        this(ErrorCode.of(type, code, message), message, null);
    }
}
