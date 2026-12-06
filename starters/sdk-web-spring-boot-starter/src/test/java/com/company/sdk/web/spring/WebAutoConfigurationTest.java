package com.company.sdk.web.spring;

import static org.assertj.core.api.Assertions.assertThat;

import com.company.sdk.web.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;

class WebAutoConfigurationTest {

    private final AutoConfigurations cfg = AutoConfigurations.of(WebAutoConfiguration.class);

    @Test
    void registersHandlerInServletApp() {
        new WebApplicationContextRunner()
                .withConfiguration(cfg)
                .run(ctx -> assertThat(ctx).hasSingleBean(GlobalExceptionHandler.class));
    }

    @Test
    void skippedOutsideWebApp() {
        new ApplicationContextRunner()
                .withConfiguration(cfg)
                .run(ctx -> assertThat(ctx).doesNotHaveBean(GlobalExceptionHandler.class));
    }

    @Test
    void disabledByProperty() {
        new WebApplicationContextRunner()
                .withConfiguration(cfg)
                .withPropertyValues("company.sdk.web.enabled=false")
                .run(ctx -> assertThat(ctx).doesNotHaveBean(GlobalExceptionHandler.class));
    }
}
