package com.company.sdk.core;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;

/** The one error body every service returns, regardless of who called. Null fields are omitted from JSON. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(String code, String message, List<Detail> details, String traceId, Instant timestamp) {

    public record Detail(String field, String message) {}

    public static ErrorResponse of(String code, String message, String traceId) {
        return new ErrorResponse(code, message, null, traceId, Instant.now());
    }

    public static ErrorResponse of(String code, String message, List<Detail> details, String traceId) {
        return new ErrorResponse(code, message, details, traceId, Instant.now());
    }
}
