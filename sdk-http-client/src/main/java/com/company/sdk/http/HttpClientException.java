package com.company.sdk.http;

import com.company.sdk.core.OutboundException;

/**
 * Base of all failures raised while calling a downstream service over HTTP. It describes what happened; the web layer
 * decides which status our own API returns. Subclasses are created by the client; callers only catch them.
 */
public abstract class HttpClientException extends OutboundException {

    protected HttpClientException(
            HttpErrorCode errorCode,
            String technicalMessage,
            String customUserMessage,
            Integer downstreamStatusCode,
            Throwable cause) {
        super(errorCode, technicalMessage, customUserMessage, downstreamStatusCode, cause);
    }

    /** Same failure, with a caller-supplied user message. Used by {@code execute(request, type, customMessage)}. */
    abstract HttpClientException withUserMessage(String customUserMessage);
}
