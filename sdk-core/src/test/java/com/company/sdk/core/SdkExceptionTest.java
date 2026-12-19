package com.company.sdk.core;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class SdkExceptionTest {

    private static final ErrorCode CODE = ErrorCode.of(ErrorType.UPSTREAM_ERROR, "X_FAILED", "default text");

    static class Out extends OutboundException {
        Out(String custom) {
            super(CODE, "technical detail", custom, 503, null);
        }
    }

    @Test
    void usesDefaultUserMessageWhenNoCustomOne() {
        assertThat(new Out(null).userMessage()).isEqualTo("default text");
        assertThat(new Out("  ").userMessage()).isEqualTo("default text");
    }

    @Test
    void usesCustomUserMessageButKeepsTechnicalMessage() {
        Out e = new Out("custom");
        assertThat(e.userMessage()).isEqualTo("custom");
        assertThat(e.getMessage()).isEqualTo("technical detail");
        assertThat(e.errorCode().code()).isEqualTo("X_FAILED");
        assertThat(e.downstreamStatusCode()).isEqualTo(503);
    }

    @Test
    void branchesAreIndependent() {
        assertThat(OutboundException.class.isAssignableFrom(ApiException.class)).isFalse();
        assertThat(ApiException.class.isAssignableFrom(OutboundException.class)).isFalse();
        assertThat(SdkException.class.isAssignableFrom(ApiException.class)).isTrue();
        assertThat(SdkException.class.isAssignableFrom(OutboundException.class)).isTrue();
    }

    @Test
    void apiExceptionSubclassesHaveDefaultCodes() {
        assertThat(new BadRequestException().errorCode().type()).isEqualTo(ErrorType.INVALID_REQUEST);
        assertThat(new UnauthorizedException().errorCode().type()).isEqualTo(ErrorType.UNAUTHENTICATED);
        assertThat(new ForbiddenException().errorCode().type()).isEqualTo(ErrorType.FORBIDDEN);
        assertThat(new ResourceNotFoundException().errorCode().code()).isEqualTo("NOT_FOUND");
        assertThat(new ConflictException().errorCode().type()).isEqualTo(ErrorType.CONFLICT);
    }

    @Test
    void apiExceptionWithCustomCodeAndMessage() {
        ApiException e = new ResourceNotFoundException("SAMPLE_NOT_FOUND", "Sample not found");
        assertThat(e.errorCode().code()).isEqualTo("SAMPLE_NOT_FOUND");
        assertThat(e.errorCode().type()).isEqualTo(ErrorType.NOT_FOUND);
        assertThat(e.userMessage()).isEqualTo("Sample not found");
    }

    @Test
    void errorResponseFactoryFillsTimestamp() {
        ErrorResponse r = ErrorResponse.of("C", "m", null);
        assertThat(r.timestamp()).isBeforeOrEqualTo(Instant.now());
        assertThat(r.details()).isNull();
    }
}
