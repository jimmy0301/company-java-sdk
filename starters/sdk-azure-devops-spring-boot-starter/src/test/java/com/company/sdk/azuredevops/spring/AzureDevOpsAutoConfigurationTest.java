package com.company.sdk.azuredevops.spring;

import static org.assertj.core.api.Assertions.assertThat;

import com.company.sdk.azuredevops.AzureDevOpsClient;
import com.company.sdk.http.spring.HttpClientAutoConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class AzureDevOpsAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(
                    AutoConfigurations.of(HttpClientAutoConfiguration.class, AzureDevOpsAutoConfiguration.class));

    @Test
    void notCreatedWithoutOrganization() {
        runner.run(ctx -> assertThat(ctx).doesNotHaveBean(AzureDevOpsClient.class));
    }

    @Test
    void createdWhenConfigured() {
        runner.withPropertyValues(
                        "company.sdk.azure-devops.organization=org",
                        "company.sdk.azure-devops.project=proj",
                        "company.sdk.azure-devops.pat=x",
                        "company.sdk.azure-devops.base-url=https://proxy.internal/ado")
                .run(ctx -> {
                    assertThat(ctx).hasSingleBean(AzureDevOpsClient.class);
                    assertThat(ctx.getBean(AzureDevOpsProperties.class).getBaseUrl())
                            .isEqualTo("https://proxy.internal/ado");
                });
    }

    @Test
    void disabledByProperty() {
        runner.withPropertyValues(
                        "company.sdk.azure-devops.organization=org",
                        "company.sdk.azure-devops.project=proj",
                        "company.sdk.azure-devops.pat=x",
                        "company.sdk.azure-devops.enabled=false")
                .run(ctx -> assertThat(ctx).doesNotHaveBean(AzureDevOpsClient.class));
    }
}
