package com.company.sdk.azuredevops;

import static com.company.sdk.azuredevops.AzureDevOpsHttp.query;

import com.company.sdk.azuredevops.model.Build;
import com.company.sdk.azuredevops.model.BuildDefinitionRef;
import com.company.sdk.azuredevops.model.Timeline;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/** CI builds: list, details, timeline (stages/jobs/tasks) and logs. */
public class BuildApi {

    private final AzureDevOpsHttp http;

    BuildApi(AzureDevOpsHttp http) {
        this.http = http;
    }

    /**
     * Build filter; null fields are not sent. {@code branch} is a full ref name; {@code statusFilter} e.g.
     * inProgress/completed/all; {@code resultFilter} e.g. succeeded/failed; {@code top} caps the result count.
     */
    public record Query(Integer definitionId, String branch, String statusFilter, String resultFilter, Integer top) {
        public static Query latest(int top) {
            return new Query(null, null, null, null, top);
        }

        public static Query forDefinition(int definitionId, int top) {
            return new Query(definitionId, null, null, null, top);
        }
    }

    /** Newest first. */
    public List<Build> list(Query q) {
        return http.json(
                        "/build/builds",
                        query(
                                "definitions", q.definitionId(),
                                "branchName", q.branch(),
                                "statusFilter", q.statusFilter(),
                                "resultFilter", q.resultFilter(),
                                "$top", q.top(),
                                "queryOrder", "queueTimeDescending"),
                        Builds.class)
                .value();
    }

    public Build get(int buildId) {
        return http.json("/build/builds/" + buildId, query(), Build.class);
    }

    public Timeline timeline(int buildId) {
        return http.json("/build/builds/" + buildId + "/timeline", query(), Timeline.class);
    }

    /** Plain-text log of one step; get the log id from {@link #timeline(int)} ({@code record.log().id()}). */
    public String logText(int buildId, int logId) {
        return http.text("/build/builds/" + buildId + "/logs/" + logId, query());
    }

    public List<BuildDefinitionRef> definitions() {
        return http.json("/build/definitions", query(), Definitions.class).value();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Builds(List<Build> value) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Definitions(List<BuildDefinitionRef> value) {}
}
