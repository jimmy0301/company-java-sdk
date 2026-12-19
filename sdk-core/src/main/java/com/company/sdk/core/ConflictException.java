package com.company.sdk.core;

/** {@link ErrorType#CONFLICT}: maps to the matching 4xx status. */
public class ConflictException extends ApiException {

    public static final ErrorCode DEFAULT = ErrorCode.of(ErrorType.CONFLICT, "CONFLICT", "Request conflicts with the current state");

    public ConflictException() {
        super(DEFAULT);
    }

    public ConflictException(String message) {
        super(DEFAULT, message);
    }

    /** Application-specific code, e.g. {@code new ConflictException("SAMPLE_CODE", "message")}. */
    public ConflictException(String code, String message) {
        super(ErrorType.CONFLICT, code, message);
    }
}
