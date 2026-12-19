package com.company.sdk.core;

/** {@link ErrorType#UNAUTHENTICATED}: maps to the matching 4xx status. */
public class UnauthorizedException extends ApiException {

    public static final ErrorCode DEFAULT = ErrorCode.of(ErrorType.UNAUTHENTICATED, "UNAUTHENTICATED", "Authentication is required");

    public UnauthorizedException() {
        super(DEFAULT);
    }

    public UnauthorizedException(String message) {
        super(DEFAULT, message);
    }

    /** Application-specific code, e.g. {@code new UnauthorizedException("SAMPLE_CODE", "message")}. */
    public UnauthorizedException(String code, String message) {
        super(ErrorType.UNAUTHENTICATED, code, message);
    }
}
