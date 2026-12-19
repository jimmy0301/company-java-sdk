package com.company.sdk.core;

/** {@link ErrorType#INVALID_REQUEST}: maps to the matching 4xx status. */
public class BadRequestException extends ApiException {

    public static final ErrorCode DEFAULT = ErrorCode.of(ErrorType.INVALID_REQUEST, "INVALID_REQUEST", "Invalid request");

    public BadRequestException() {
        super(DEFAULT);
    }

    public BadRequestException(String message) {
        super(DEFAULT, message);
    }

    /** Application-specific code, e.g. {@code new BadRequestException("SAMPLE_CODE", "message")}. */
    public BadRequestException(String code, String message) {
        super(ErrorType.INVALID_REQUEST, code, message);
    }
}
