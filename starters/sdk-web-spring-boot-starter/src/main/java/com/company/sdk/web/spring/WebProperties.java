package com.company.sdk.web.spring;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Binds {@code company.sdk.web.*}. */
@Getter
@Setter
@ConfigurationProperties(prefix = "company.sdk.web")
public class WebProperties {

    private boolean enabled = true;

    /** MDC key holding the trace id that is copied into error responses. */
    private String traceIdKey = "traceId";
}
