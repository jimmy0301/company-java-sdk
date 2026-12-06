package com.company.sdk.azuredevops;

import static com.company.sdk.azuredevops.AzureDevOpsHttp.query;

import com.company.sdk.azuredevops.model.Release;
import com.company.sdk.azuredevops.model.ReleaseDefinitionRef;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/** Classic release pipelines (served from the {@code vsrm} host, see {@link AzureDevOpsConfig#releaseBaseUrl()}). */
public class ReleaseApi {

    private final AzureDevOpsHttp http;

    ReleaseApi(AzureDevOpsHttp http) {
        this.http = http;
    }

    public List<ReleaseDefinitionRef> definitions() {
        return http.releaseJson("/release/definitions", query(), Definitions.class)
                .value();
    }

    /** Newest first. {@code definitionId} may be null for all definitions. */
    public List<Release> list(Integer definitionId, int top) {
        return http.releaseJson(
                        "/release/releases",
                        query("definitionId", definitionId, "$top", top, "queryOrder", "descending"),
                        Releases.class)
                .value();
    }

    /** Full release including per-environment deployment status. */
    public Release get(int releaseId) {
        return http.releaseJson("/release/releases/" + releaseId, query(), Release.class);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Definitions(List<ReleaseDefinitionRef> value) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Releases(List<Release> value) {}
}
