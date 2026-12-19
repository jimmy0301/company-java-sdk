package com.company.sdk.http;

/** A 2xx response whose body could not be deserialized into the requested type. */
public class HttpResponseException extends HttpClientException {

    public HttpResponseException(String technicalMessage, Throwable cause) {
        this(technicalMessage, null, cause);
    }

    HttpResponseException(String technicalMessage, String custom, Throwable cause) {
        super(HttpErrorCode.HTTP_RESPONSE_DESERIALIZATION_FAILED, technicalMessage, custom, null, cause);
    }

    @Override
    HttpClientException withUserMessage(String custom) {
        return new HttpResponseException(getMessage(), custom, getCause());
    }
}
