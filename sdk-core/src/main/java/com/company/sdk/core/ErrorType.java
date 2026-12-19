package com.company.sdk.core;

/** Framework-free classification of an error. The web layer maps it to an HTTP status. */
public enum ErrorType {
    INVALID_REQUEST,
    UNAUTHENTICATED,
    FORBIDDEN,
    NOT_FOUND,
    CONFLICT,
    INTERNAL,
    /** A downstream service failed or returned an unusable answer. */
    UPSTREAM_ERROR,
    /** A downstream service (or our own client resources) is unavailable. */
    SERVICE_UNAVAILABLE,
    UPSTREAM_TIMEOUT
}
