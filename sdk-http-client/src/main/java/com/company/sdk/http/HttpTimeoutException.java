package com.company.sdk.http;

/** A connect, response or connection-pool timeout expired. */
public class HttpTimeoutException extends HttpTransportException {

    /** Which timeout fired. */
    public enum TimeoutType {
        CONNECT,
        RESPONSE,
        CONNECTION_POOL
    }

    private final TimeoutType timeoutType;

    public HttpTimeoutException(TimeoutType timeoutType, String technicalMessage, Throwable cause) {
        this(timeoutType, technicalMessage, null, cause);
    }

    HttpTimeoutException(TimeoutType timeoutType, String technicalMessage, String custom, Throwable cause) {
        super(
                timeoutType == TimeoutType.CONNECTION_POOL
                        ? HttpErrorCode.HTTP_CONNECTION_POOL_TIMEOUT
                        : HttpErrorCode.HTTP_TIMEOUT,
                technicalMessage,
                custom,
                cause);
        this.timeoutType = timeoutType;
    }

    public TimeoutType timeoutType() {
        return timeoutType;
    }

    @Override
    HttpClientException withUserMessage(String custom) {
        return new HttpTimeoutException(timeoutType, getMessage(), custom, getCause());
    }
}
