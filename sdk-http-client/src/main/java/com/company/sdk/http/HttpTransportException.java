package com.company.sdk.http;

/** The request never produced an HTTP response: timeout, connection or TLS failure. */
public abstract class HttpTransportException extends HttpClientException {

    protected HttpTransportException(
            HttpErrorCode errorCode, String technicalMessage, String customUserMessage, Throwable cause) {
        super(errorCode, technicalMessage, customUserMessage, null, cause);
    }
}
