package com.company.sdk.web;

import com.company.sdk.core.ErrorType;
import com.company.sdk.core.OutboundException;
import com.company.sdk.core.SdkException;

/**
 * Default policy. Our own API errors (and anything else) map by {@link ErrorType}. Failures calling other services never leak the
 * downstream contract: 503 and 504 are passed on, everything else (including 401, 403, 404 and 500) becomes 502, so a
 * downstream 401 cannot make a frontend think the user's session expired.
 */
public class DefaultExceptionStatusMapper implements ExceptionStatusMapper {

    @Override
    public int resolve(SdkException exception) {
        if (exception instanceof OutboundException outbound) {
            Integer downstream = outbound.downstreamStatusCode();
            if (downstream != null) {
                return switch (downstream) {
                    case 503 -> 503;
                    case 504 -> 504;
                    default -> 502;
                };
            }
            return switch (exception.errorCode().type()) {
                case SERVICE_UNAVAILABLE -> 503;
                case UPSTREAM_TIMEOUT -> 504;
                case UPSTREAM_ERROR -> 502;
                default -> 500;
            };
        }
        return fromType(exception.errorCode().type());
    }

    private static int fromType(ErrorType type) {
        return switch (type) {
            case INVALID_REQUEST -> 400;
            case UNAUTHENTICATED -> 401;
            case FORBIDDEN -> 403;
            case NOT_FOUND -> 404;
            case CONFLICT -> 409;
            case UPSTREAM_ERROR -> 502;
            case SERVICE_UNAVAILABLE -> 503;
            case UPSTREAM_TIMEOUT -> 504;
            case INTERNAL -> 500;
        };
    }
}
