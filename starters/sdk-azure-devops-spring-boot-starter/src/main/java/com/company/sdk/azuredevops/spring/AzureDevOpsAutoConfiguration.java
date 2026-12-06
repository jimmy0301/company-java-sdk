package com.company.sdk.azuredevops.spring;

import com.company.sdk.azuredevops.AzureDevOpsClient;
import com.company.sdk.http.HttpClient;
import com.company.sdk.http.spring.HttpClientAutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Creates an {@link AzureDevOpsClient} when {@code company.sdk.azure-devops.organization} is set and an
 * {@link HttpClient} bean exists (provided by sdk-http-client-spring-boot-starter).
 */
@AutoConfiguration(after = HttpClientAutoConfiguration.class)
@ConditionalOnProperty(prefix = "company.sdk.azure-devops", name = "organization")
@ConditionalOnProperty(prefix = "company.sdk.azure-devops", name = "enabled", matchIfMissing = true)
@EnableConfigurationProperties(AzureDevOpsProperties.class)
public class AzureDevOpsAutoConfiguration {

    @Bean
    @ConditionalOnBean(HttpClient.class)
    @ConditionalOnMissingBean(AzureDevOpsClient.class)
    public AzureDevOpsClient azureDevOpsClient(HttpClient http, AzureDevOpsProperties properties) {
        return new AzureDevOpsClient(http, properties.toConfig());
    }
}
