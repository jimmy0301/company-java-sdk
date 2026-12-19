package com.company.sdk.web.spring;

import com.company.sdk.web.DefaultExceptionStatusMapper;
import com.company.sdk.web.ExceptionStatusMapper;
import com.company.sdk.web.GlobalExceptionHandler;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Registers the status mapper and {@link GlobalExceptionHandler} in servlet web apps. Define your own
 * {@link ExceptionStatusMapper} to change statuses, your own handler to replace it, or set
 * {@code company.sdk.web.enabled=false}.
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnProperty(prefix = "company.sdk.web", name = "enabled", matchIfMissing = true)
@EnableConfigurationProperties(WebProperties.class)
public class WebAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(ExceptionStatusMapper.class)
    public ExceptionStatusMapper sdkExceptionStatusMapper() {
        return new DefaultExceptionStatusMapper();
    }

    @Bean
    @ConditionalOnMissingBean(GlobalExceptionHandler.class)
    public GlobalExceptionHandler sdkGlobalExceptionHandler(ExceptionStatusMapper mapper, WebProperties properties) {
        return new GlobalExceptionHandler(mapper, properties.getTraceIdKey());
    }

    @Bean
    @ConditionalOnMissingBean(com.company.sdk.web.TraceIdFilter.class)
    @ConditionalOnProperty(prefix = "company.sdk.web.trace-id-filter", name = "enabled", matchIfMissing = true)
    public com.company.sdk.web.TraceIdFilter sdkTraceIdFilter(WebProperties p) {
        return new com.company.sdk.web.TraceIdFilter(p.getTraceIdKey(), p.getTraceIdFilter().getHeader());
    }

    @Bean
    @ConditionalOnMissingBean(com.company.sdk.web.RequestLoggingFilter.class)
    @ConditionalOnProperty(prefix = "company.sdk.web.request-logging", name = "enabled", matchIfMissing = true)
    public com.company.sdk.web.RequestLoggingFilter sdkRequestLoggingFilter(WebProperties p) {
        WebProperties.RequestLogging l = p.getRequestLogging();
        return new com.company.sdk.web.RequestLoggingFilter(
                l.isBody(), l.getMaxBodyLength(), l.getMaskFields(), l.getExcludePaths());
    }
}
