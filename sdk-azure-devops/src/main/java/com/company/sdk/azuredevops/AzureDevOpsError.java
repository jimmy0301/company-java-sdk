package com.company.sdk.azuredevops;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Error body Azure DevOps returns for non-2xx answers. The field names follow what Azure DevOps commonly returns and
 * have not been checked against its documentation or live responses, so every field may be null and parsing never fails.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AzureDevOpsError(String message, String typeKey, String typeName, Object errorCode) {

    static final int MAX_LENGTH = 500;
    static final AzureDevOpsError EMPTY = new AzureDevOpsError(null, null, null, null);

    /** Returns {@link #EMPTY} unless {@code body} is a JSON object we can read. Long text is truncated. */
    static AzureDevOpsError parse(String body, com.company.sdk.http.JsonCodec codec) {
        if (body == null || !body.stripLeading().startsWith("{")) {
            return EMPTY;
        }
        try {
            AzureDevOpsError e = codec.fromJson(body, AzureDevOpsError.class);
            return e == null ? EMPTY : new AzureDevOpsError(cut(e.message), cut(e.typeKey), cut(e.typeName), e.errorCode);
        } catch (RuntimeException ex) {
            return EMPTY;
        }
    }

    private static String cut(String s) {
        return s == null || s.length() <= MAX_LENGTH ? s : s.substring(0, MAX_LENGTH);
    }
}
