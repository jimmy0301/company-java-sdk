package com.company.sdk.azuredevops;

import static com.company.sdk.azuredevops.AzureDevOpsHttp.query;
import static com.company.sdk.azuredevops.AzureDevOpsHttp.seg;

import com.company.sdk.azuredevops.model.WorkItem;
import com.company.sdk.azuredevops.model.WorkItemComment;
import com.company.sdk.azuredevops.model.WorkItemUpdate;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/** Work items: by id (single and batch), linked to a PR, comments and history. Read-only. */
public class WorkItemApi {

    private static final int BATCH = 200; // API limit for ids per request
    private static final int PAGE = 200;
    private static final int MAX_PAGES = 100;
    /** The work item comments endpoint only exists as a preview API. */
    private static final String COMMENTS_API_VERSION = "7.1-preview.4";

    private final AzureDevOpsHttp http;

    WorkItemApi(AzureDevOpsHttp http) {
        this.http = http;
    }

    /** One work item with its relations (links). Throws {@link AzureDevOpsException} (404) if it does not exist. */
    public WorkItem get(int id) {
        return http.json("/wit/workitems/" + id, query("$expand", "relations"), WorkItem.class);
    }

    /** Several work items, requested in chunks of 200. Unknown ids are skipped; order follows {@code ids}. */
    public List<WorkItem> getAll(List<Integer> ids) {
        List<WorkItem> out = new ArrayList<>();
        for (int i = 0; i < ids.size(); i += BATCH) {
            String chunk = ids.subList(i, Math.min(i + BATCH, ids.size())).stream()
                    .map(String::valueOf)
                    .collect(Collectors.joining(","));
            WorkItems r = http.json(
                    "/wit/workitems", query("ids", chunk, "$expand", "relations", "errorPolicy", "omit"), WorkItems.class);
            if (r.value() != null) {
                r.value().stream().filter(Objects::nonNull).forEach(out::add);
            }
        }
        return out;
    }

    /** Work items linked to a pull request. */
    public List<WorkItem> forPullRequest(String repository, int pullRequestId) {
        Refs refs = http.json(
                "/git/repositories/" + seg(repository) + "/pullrequests/" + pullRequestId + "/workitems",
                query(),
                Refs.class);
        if (refs.value() == null || refs.value().isEmpty()) {
            return List.of();
        }
        return getAll(refs.value().stream().map(r -> Integer.parseInt(r.id())).toList());
    }

    /** Comments, oldest first by default; follows the continuation token until all are read. */
    public List<WorkItemComment> comments(int workItemId) {
        List<WorkItemComment> out = new ArrayList<>();
        String token = null;
        for (int page = 0; page < MAX_PAGES; page++) {
            Comments c = http.json(
                    "/wit/workItems/" + workItemId + "/comments",
                    query("$top", PAGE, "continuationToken", token),
                    Comments.class,
                    COMMENTS_API_VERSION);
            if (c.comments() != null) {
                out.addAll(c.comments());
            }
            token = c.continuationToken();
            if (token == null || token.isBlank()) {
                break;
            }
        }
        return out;
    }

    /** History as a list of updates: who changed which fields, with old and new values. */
    public List<WorkItemUpdate> updates(int workItemId) {
        return paged("/wit/workItems/" + workItemId + "/updates", Updates.class, Updates::value);
    }

    /** History as full snapshots, one work item state per revision. */
    public List<WorkItem> revisions(int workItemId) {
        return paged("/wit/workItems/" + workItemId + "/revisions", Revisions.class, Revisions::value);
    }

    private <R, T> List<T> paged(String path, Class<R> type, java.util.function.Function<R, List<T>> values) {
        List<T> out = new ArrayList<>();
        for (int page = 0, skip = 0; page < MAX_PAGES; page++, skip += PAGE) {
            List<T> chunk = values.apply(http.json(path, query("$top", PAGE, "$skip", skip), type));
            if (chunk == null || chunk.isEmpty()) {
                break;
            }
            out.addAll(chunk);
            if (chunk.size() < PAGE) {
                break;
            }
        }
        return out;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record WorkItems(List<WorkItem> value) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Ref(String id) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Refs(List<Ref> value) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Comments(List<WorkItemComment> comments, String continuationToken) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Updates(List<WorkItemUpdate> value) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Revisions(List<WorkItem> value) {}
}
