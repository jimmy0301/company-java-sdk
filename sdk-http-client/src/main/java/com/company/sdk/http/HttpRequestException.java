package com.company.sdk.http;

/** The request could not be built: invalid URL or a body that cannot be serialized. A bug on our side, not downstream's. */
public class HttpRequestException extends HttpClientException {

    public HttpRequestException(HttpErrorCode errorCode, String technicalMessage, Throwable cause) {
        this(errorCode, technicalMessage, null, cause);
    }

    HttpRequestException(HttpErrorCode errorCode, String technicalMessage, String custom, Throwable cause) {
        super(errorCode, technicalMessage, custom, null, cause);
    }

    @Override
    HttpClientException withUserMessage(String custom) {
        return new HttpRequestException((HttpErrorCode) errorCode(), getMessage(), custom, getCause());
    }
}
