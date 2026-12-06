package com.company.sdk.http.spring;

import static org.assertj.core.api.Assertions.assertThat;

import com.company.sdk.http.HttpClient;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

class HttpClientAutoConfigurationTest {

    private final ApplicationContextRunner runner =
            new ApplicationContextRunner().withConfiguration(AutoConfigurations.of(HttpClientAutoConfiguration.class));

    @Test
    void createsClientByDefault() {
        runner.run(ctx -> assertThat(ctx).hasSingleBean(HttpClient.class));
    }

    @Test
    void bindsProperties() {
        runner.withPropertyValues("company.sdk.http-client.max-retries=3", "company.sdk.http-client.connect-timeout=7s")
                .run(ctx -> {
                    HttpClientProperties p = ctx.getBean(HttpClientProperties.class);
                    assertThat(p.getMaxRetries()).isEqualTo(3);
                    assertThat(p.getConnectTimeout().toSeconds()).isEqualTo(7);
                });
    }

    @Test
    void usesUserObjectMapperForJson() {
        runner.withBean(tools.jackson.databind.ObjectMapper.class, tools.jackson.databind.json.JsonMapper::new)
                .run(ctx -> assertThat(ctx).hasSingleBean(com.company.sdk.http.JsonCodec.class));
    }

    @Test
    void disabledByProperty() {
        runner.withPropertyValues("company.sdk.http-client.enabled=false")
                .run(ctx -> assertThat(ctx).doesNotHaveBean(HttpClient.class));
    }

    @Test
    void userBeanOverrides() {
        runner.withUserConfiguration(Custom.class).run(ctx -> {
            assertThat(ctx).hasSingleBean(HttpClient.class);
            assertThat(ctx.getBean(HttpClient.class)).isSameAs(ctx.getBean(Custom.class).mine);
        });
    }

    @Configuration
    static class Custom {
        final HttpClient mine = new com.company.sdk.http.ApacheHttpClient();

        @Bean
        HttpClient myClient() {
            return mine;
        }
    }
}
