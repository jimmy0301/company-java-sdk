package com.company.sdk.azuredevops;

import static com.company.sdk.azuredevops.AzureDevOpsHttp.query;
import static com.company.sdk.azuredevops.AzureDevOpsHttp.seg;

import com.company.sdk.azuredevops.model.FileChange;
import com.company.sdk.azuredevops.model.FileVersions;
import com.company.sdk.azuredevops.model.GitItem;
import com.company.sdk.azuredevops.model.GitVersion;
import com.company.sdk.azuredevops.model.PullRequest;
import com.company.sdk.azuredevops.model.PullRequestChanges;
import com.company.sdk.azuredevops.model.FileLocation;
import com.company.sdk.azuredevops.model.FilePosition;
import com.company.sdk.azuredevops.model.PullRequestIteration;
import com.company.sdk.azuredevops.model.PullRequestThread;
import com.company.sdk.azuredevops.model.ThreadComment;
import com.company.sdk.azuredevops.model.ThreadContext;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Pull requests and their changed files. Azure DevOps has no text-diff endpoint, so, like its web UI, this API lists
 * the changed files of an iteration and lets you read the file content on both sides; comparing is up to the caller.
 * The "before" side is the merge base ({@code commonRefCommit}), the "after" side the PR source commit.
 */
public class PullRequestApi {

    private static final int CHANGES_PAGE = 100;
    private static final int MAX_PAGES = 100;

    private final AzureDevOpsHttp http;
    private final RepositoryApi repositories;

    PullRequestApi(AzureDevOpsHttp http, RepositoryApi repositories) {
        this.http = http;
        this.repositories = repositories;
    }

    /** Search filter. {@code status}: active (default), abandoned, completed or all. Null fields are not sent. */
    public record Query(String status, String sourceBranch, String targetBranch, Integer top, Integer skip) {
        public static Query active() {
            return new Query("active", null, null, null, null);
        }

        public static Query withStatus(String status) {
            return new Query(status, null, null, null, null);
        }

        Map<String, String> toParams() {
            return query(
                    "searchCriteria.status", status,
                    "searchCriteria.sourceRefName", sourceBranch,
                    "searchCriteria.targetRefName", targetBranch,
                    "$top", top,
                    "$skip", skip);
        }
    }

    /** Pull requests of one repository. Branch filters take full ref names ({@code refs/heads/main}). */
    public List<PullRequest> list(String repository, Query query) {
        return http.json("/git/repositories/" + seg(repository) + "/pullrequests", query.toParams(), PullRequests.class)
                .value();
    }

    /** Pull requests across all repositories of the project. */
    public List<PullRequest> listForProject(Query query) {
        return http.json("/git/pullrequests", query.toParams(), PullRequests.class)
                .value();
    }

    public PullRequest get(String repository, int pullRequestId) {
        return http.json("/git/repositories/" + seg(repository) + "/pullrequests/" + pullRequestId, query(), PullRequest.class);
    }

    public List<PullRequestIteration> iterations(String repository, int pullRequestId) {
        return http.json(iterationsPath(repository, pullRequestId), query(), Iterations.class)
                .value();
    }

    /** Changed files in the latest iteration. */
    public PullRequestChanges changes(String repository, int pullRequestId) {
        PullRequestIteration latest = iterations(repository, pullRequestId).stream()
                .max(Comparator.comparingInt(PullRequestIteration::id))
                .orElseThrow(() -> new IllegalStateException("pull request " + pullRequestId + " has no iterations"));
        return changes(repository, pullRequestId, latest);
    }

    public PullRequestChanges changes(String repository, int pullRequestId, PullRequestIteration iteration) {
        String before = iteration.commonRefCommit() != null
                ? iteration.commonRefCommit().commitId()
                : iteration.targetRefCommit().commitId();
        String after = iteration.sourceRefCommit().commitId();
        List<FileChange> files = new ArrayList<>();
        int skip = 0;
        for (int page = 0; page < MAX_PAGES; page++) {
            IterationChanges c = http.json(
                    iterationsPath(repository, pullRequestId) + "/" + iteration.id() + "/changes",
                    query("$top", CHANGES_PAGE, "$skip", skip),
                    IterationChanges.class);
            if (c.changeEntries() != null) {
                for (Entry e : c.changeEntries()) {
                    GitItem item = e.item();
                    if (item != null && !Boolean.TRUE.equals(item.isFolder())) {
                        files.add(new FileChange(item.path(), e.originalPath(), e.changeType(), before, after));
                    }
                }
            }
            Integer next = c.nextSkip();
            if (next == null || next <= skip) {
                break;
            }
            skip = next;
        }
        return new PullRequestChanges(iteration, files);
    }

    /** Both versions of one changed file of a pull request. */
    public FileVersions fileVersions(String repository, FileChange change) {
        return repositories.fileVersions(
                repository, change, GitVersion.commit(change.beforeCommit()), GitVersion.commit(change.afterCommit()));
    }

    /** Both versions of every changed file in the latest iteration (one or two requests per file). */
    public List<FileVersions> allFileVersions(String repository, int pullRequestId) {
        return changes(repository, pullRequestId).files().stream()
                .map(f -> fileVersions(repository, f))
                .toList();
    }

    /** All threads of a PR, including system-generated ones (see {@link ThreadComment#isSystem()}). */
    public List<PullRequestThread> threads(String repository, int pullRequestId) {
        return http.json(threadsPath(repository, pullRequestId), query(), Threads.class).value();
    }

    /**
     * WRITES to Azure DevOps (needs a PAT with Code: Read &amp; Write): starts a new comment thread. A null
     * {@code location} makes a general PR comment; otherwise the comment is anchored to a line of a file.
     */
    public PullRequestThread createThread(String repository, int pullRequestId, String content, FileLocation location) {
        ThreadContext context = null;
        if (location != null) {
            FilePosition pos = new FilePosition(location.line(), 1);
            context = location.rightSide()
                    ? new ThreadContext(location.path(), pos, pos, null, null)
                    : new ThreadContext(location.path(), null, null, pos, pos);
        }
        NewThread body = new NewThread(List.of(new NewComment(0, content, "text")), "active", context);
        return http.postJson(threadsPath(repository, pullRequestId), body, PullRequestThread.class);
    }

    /** WRITES to Azure DevOps: a general (not file-anchored) PR comment. */
    public PullRequestThread createThread(String repository, int pullRequestId, String content) {
        return createThread(repository, pullRequestId, content, null);
    }

    /** WRITES to Azure DevOps: replies to a comment in an existing thread. */
    public ThreadComment reply(String repository, int pullRequestId, int threadId, int parentCommentId, String content) {
        return http.postJson(
                threadsPath(repository, pullRequestId) + "/" + threadId + "/comments",
                new NewComment(parentCommentId, content, "text"),
                ThreadComment.class);
    }

    private static String threadsPath(String repository, int pullRequestId) {
        return "/git/repositories/" + seg(repository) + "/pullrequests/" + pullRequestId + "/threads";
    }

    private static String iterationsPath(String repository, int pullRequestId) {
        return "/git/repositories/" + seg(repository) + "/pullrequests/" + pullRequestId + "/iterations";
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PullRequests(List<PullRequest> value) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Iterations(List<PullRequestIteration> value) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Threads(List<PullRequestThread> value) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record NewComment(int parentCommentId, String content, String commentType) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record NewThread(List<NewComment> comments, String status, ThreadContext threadContext) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Entry(String changeType, GitItem item, String originalPath) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record IterationChanges(List<Entry> changeEntries, Integer nextSkip) {}
}
