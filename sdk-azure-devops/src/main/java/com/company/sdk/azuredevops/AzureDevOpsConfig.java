package com.company.sdk.azuredevops;

/**
 * Connection settings. Both base URLs are configurable (e.g. to go through a reverse proxy or gateway); the release
 * API lives on a different host ({@code vsrm.dev.azure.com}) than the rest.
 */
public record AzureDevOpsConfig(
        String baseUrl, String releaseBaseUrl, String organization, String project, String pat, String apiVersion) {

    public static final String DEFAULT_BASE_URL = "https://dev.azure.com";
    public static final String DEFAULT_RELEASE_BASE_URL = "https://vsrm.dev.azure.com";
    public static final String DEFAULT_API_VERSION = "7.1";

    public AzureDevOpsConfig {
        require(baseUrl, "baseUrl");
        require(releaseBaseUrl, "releaseBaseUrl");
        require(organization, "organization");
        require(project, "project");
        require(pat, "pat");
        require(apiVersion, "apiVersion");
        baseUrl = stripTrailingSlash(baseUrl);
        releaseBaseUrl = stripTrailingSlash(releaseBaseUrl);
    }

    public static AzureDevOpsConfig of(String organization, String project, String pat) {
        return new AzureDevOpsConfig(
                DEFAULT_BASE_URL, DEFAULT_RELEASE_BASE_URL, organization, project, pat, DEFAULT_API_VERSION);
    }

    /** Defaults for both base URLs and the api-version; organization, project and pat are required. */
    public static Builder builder() {
        return new Builder();
    }

    public Builder toBuilder() {
        return new Builder()
                .baseUrl(baseUrl)
                .releaseBaseUrl(releaseBaseUrl)
                .organization(organization)
                .project(project)
                .pat(pat)
                .apiVersion(apiVersion);
    }

    public static final class Builder {
        private String baseUrl = DEFAULT_BASE_URL;
        private String releaseBaseUrl = DEFAULT_RELEASE_BASE_URL;
        private String organization;
        private String project;
        private String pat;
        private String apiVersion = DEFAULT_API_VERSION;

        private Builder() {}

        /** For a reverse proxy or gateway in front of dev.azure.com. */
        public Builder baseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
            return this;
        }

        /** The release API is served from a separate host (vsrm.dev.azure.com). */
        public Builder releaseBaseUrl(String releaseBaseUrl) {
            this.releaseBaseUrl = releaseBaseUrl;
            return this;
        }

        public Builder organization(String organization) {
            this.organization = organization;
            return this;
        }

        public Builder project(String project) {
            this.project = project;
            return this;
        }

        /** Personal access token. Keep it out of source control (environment variable or secret store). */
        public Builder pat(String pat) {
            this.pat = pat;
            return this;
        }

        public Builder apiVersion(String apiVersion) {
            this.apiVersion = apiVersion;
            return this;
        }

        /** @throws IllegalArgumentException if a required value is blank */
        public AzureDevOpsConfig build() {
            return new AzureDevOpsConfig(baseUrl, releaseBaseUrl, organization, project, pat, apiVersion);
        }
    }

    public AzureDevOpsConfig withBaseUrl(String baseUrl) {
        return new AzureDevOpsConfig(baseUrl, releaseBaseUrl, organization, project, pat, apiVersion);
    }

    public AzureDevOpsConfig withReleaseBaseUrl(String releaseBaseUrl) {
        return new AzureDevOpsConfig(baseUrl, releaseBaseUrl, organization, project, pat, apiVersion);
    }

    public AzureDevOpsConfig withProject(String project) {
        return new AzureDevOpsConfig(baseUrl, releaseBaseUrl, organization, project, pat, apiVersion);
    }

    private static void require(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }

    private static String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    /** Never prints the PAT. */
    @Override
    public String toString() {
        return "AzureDevOpsConfig[baseUrl=" + baseUrl + ", releaseBaseUrl=" + releaseBaseUrl + ", organization="
                + organization + ", project=" + project + ", pat=***, apiVersion=" + apiVersion + "]";
    }
}
