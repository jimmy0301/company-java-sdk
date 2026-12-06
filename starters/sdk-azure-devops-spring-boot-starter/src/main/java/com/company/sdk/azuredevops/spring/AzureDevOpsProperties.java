package com.company.sdk.azuredevops.spring;

import com.company.sdk.azuredevops.AzureDevOpsConfig;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Binds {@code company.sdk.azure-devops.*}. Keep {@code pat} out of Git: supply it via an environment variable. */
@Getter
@Setter
@ConfigurationProperties(prefix = "company.sdk.azure-devops")
public class AzureDevOpsProperties {

    private boolean enabled = true;
    private String baseUrl = AzureDevOpsConfig.DEFAULT_BASE_URL;
    private String releaseBaseUrl = AzureDevOpsConfig.DEFAULT_RELEASE_BASE_URL;
    private String organization;
    private String project;
    private String pat;
    private String apiVersion = AzureDevOpsConfig.DEFAULT_API_VERSION;

    AzureDevOpsConfig toConfig() {
        return new AzureDevOpsConfig(baseUrl, releaseBaseUrl, organization, project, pat, apiVersion);
    }
}
