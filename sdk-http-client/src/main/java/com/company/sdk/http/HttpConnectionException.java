package com.company.sdk.http;

/** Connection refused, DNS failure, other I/O error, or the calling thread was interrupted. */
public class HttpConnectionException extends HttpTransportException {

    public HttpConnectionException(String technicalMessage, Throwable cause) {
        this(HttpErrorCode.HTTP_CONNECTION_FAILED, technicalMessage, null, cause);
    }

    HttpConnectionException(HttpErrorCode code, String technicalMessage, String custom, Throwable cause) {
        super(code, technicalMessage, custom, cause);
    }

    /** Interrupted while waiting (for example during retry backoff). */
    static HttpConnectionException interrupted(String technicalMessage, Throwable cause) {
        return new HttpConnectionException(HttpErrorCode.HTTP_INTERRUPTED, technicalMessage, null, cause);
    }

    @Override
    HttpClientException withUserMessage(String custom) {
        return new HttpConnectionException((HttpErrorCode) errorCode(), getMessage(), custom, getCause());
    }
}
