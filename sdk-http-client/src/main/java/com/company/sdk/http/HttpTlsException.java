package com.company.sdk.http;

/** TLS handshake or certificate failure. */
public class HttpTlsException extends HttpTransportException {

    public HttpTlsException(String technicalMessage, Throwable cause) {
        this(technicalMessage, null, cause);
    }

    HttpTlsException(String technicalMessage, String custom, Throwable cause) {
        super(HttpErrorCode.HTTP_TLS_ERROR, technicalMessage, custom, cause);
    }

    @Override
    HttpClientException withUserMessage(String custom) {
        return new HttpTlsException(getMessage(), custom, getCause());
    }
}
