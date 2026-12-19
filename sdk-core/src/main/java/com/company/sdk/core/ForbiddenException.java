package com.company.sdk.core;

/** {@link ErrorType#FORBIDDEN}: maps to the matching 4xx status. */
public class ForbiddenException extends ApiException {

    public static final ErrorCode DEFAULT = ErrorCode.of(ErrorType.FORBIDDEN, "FORBIDDEN", "Access is denied");

    public ForbiddenException() {
        super(DEFAULT);
    }

    public ForbiddenException(String message) {
        super(DEFAULT, message);
    }

    /** Application-specific code, e.g. {@code new ForbiddenException("SAMPLE_CODE", "message")}. */
    public ForbiddenException(String code, String message) {
        super(ErrorType.FORBIDDEN, code, message);
    }
}
