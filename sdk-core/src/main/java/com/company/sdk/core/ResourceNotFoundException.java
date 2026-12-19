package com.company.sdk.core;

/** {@link ErrorType#NOT_FOUND}: maps to the matching 4xx status. */
public class ResourceNotFoundException extends ApiException {

    public static final ErrorCode DEFAULT = ErrorCode.of(ErrorType.NOT_FOUND, "NOT_FOUND", "Resource not found");

    public ResourceNotFoundException() {
        super(DEFAULT);
    }

    public ResourceNotFoundException(String message) {
        super(DEFAULT, message);
    }

    /** Application-specific code, e.g. {@code new ResourceNotFoundException("SAMPLE_CODE", "message")}. */
    public ResourceNotFoundException(String code, String message) {
        super(ErrorType.NOT_FOUND, code, message);
    }
}
