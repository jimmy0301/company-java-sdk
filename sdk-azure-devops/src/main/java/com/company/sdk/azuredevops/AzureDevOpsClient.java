package com.company.sdk.azuredevops;

import com.company.sdk.http.HttpClient;

/**
 * Azure DevOps Services client. Read-only except {@link PullRequestApi#createThread} and {@link PullRequestApi#reply}. Authenticates with a PAT (Basic auth). Errors surface as the
 * {@code sdk-http-client} exceptions: {@code HttpStatusException} for non-2xx (401/403/404...), {@code
 * HttpClientException} for connection problems. Create one instance and share it; the {@link HttpClient} you pass in
 * is not closed by this class.
 */
public final class AzureDevOpsClient {

    private final HttpClient http;
    private final AzureDevOpsConfig config;
    private final RepositoryApi repositories;
    private final PullRequestApi pullRequests;
    private final BuildApi builds;
    private final ReleaseApi releases;
    private final WorkItemApi workItems;

    public AzureDevOpsClient(HttpClient http, AzureDevOpsConfig config) {
        this.http = http;
        this.config = config;
        AzureDevOpsHttp h = new AzureDevOpsHttp(http, config);
        this.repositories = new RepositoryApi(h);
        this.pullRequests = new PullRequestApi(h, repositories);
        this.builds = new BuildApi(h);
        this.releases = new ReleaseApi(h);
        this.workItems = new WorkItemApi(h);
    }

    public RepositoryApi repositories() {
        return repositories;
    }

    public PullRequestApi pullRequests() {
        return pullRequests;
    }

    public BuildApi builds() {
        return builds;
    }

    public ReleaseApi releases() {
        return releases;
    }

    public WorkItemApi workItems() {
        return workItems;
    }

    /** A client for another project in the same organization, sharing the same {@link HttpClient}. */
    public AzureDevOpsClient forProject(String project) {
        return new AzureDevOpsClient(http, config.withProject(project));
    }
}
