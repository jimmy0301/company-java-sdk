package com.company.sdk.web.spring;

import static org.assertj.core.api.Assertions.assertThat;

import com.company.sdk.web.DefaultExceptionStatusMapper;
import com.company.sdk.web.ExceptionStatusMapper;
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

    @Test
    void userMapperIsUsedAndDefaultBacksOff() {
        new WebApplicationContextRunner()
                .withConfiguration(cfg)
                .withBean(ExceptionStatusMapper.class, () -> e -> 418)
                .run(ctx -> {
                    assertThat(ctx).hasSingleBean(ExceptionStatusMapper.class);
                    assertThat(ctx.getBean(ExceptionStatusMapper.class).resolve(null)).isEqualTo(418);
                    assertThat(ctx).hasSingleBean(GlobalExceptionHandler.class);
                });
    }

    @Test
    void registersDefaultMapper() {
        new WebApplicationContextRunner()
                .withConfiguration(cfg)
                .run(ctx -> assertThat(ctx.getBean(ExceptionStatusMapper.class))
                        .isInstanceOf(DefaultExceptionStatusMapper.class));
    }
}
