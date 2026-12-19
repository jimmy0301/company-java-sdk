package com.company.sdk.azuredevops;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.company.sdk.azuredevops.model.Build;
import com.company.sdk.azuredevops.model.FileChange;
import com.company.sdk.azuredevops.model.FileVersions;
import com.company.sdk.azuredevops.model.GitVersion;
import com.company.sdk.azuredevops.model.PullRequest;
import com.company.sdk.azuredevops.model.PullRequestChanges;
import com.company.sdk.azuredevops.model.Release;
import com.company.sdk.http.ApacheHttpClient;
import com.company.sdk.http.HttpStatusException;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AzureDevOpsClientTest {

    private static final String PREFIX = "/myorg/My%20Project/_apis";
    private static final String BASE = "aaa111";
    private static final String HEAD = "bbb222";

    private HttpServer server;
    private ApacheHttpClient http;
    private AzureDevOpsClient client;
    private final List<String> requests = new ArrayList<>();
    private final List<String> authHeaders = new ArrayList<>();
    private final List<String> bodies = new ArrayList<>();
    private int forcedStatus;
    private String forcedBody = "";

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", ex -> {
            String uri = ex.getRequestURI().toString();
            String method = ex.getRequestMethod();
            bodies.add(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            requests.add(method + " " + uri);
            authHeaders.add(ex.getRequestHeaders().getFirst("Authorization"));
            String path = ex.getRequestURI().getRawPath();
            String q = ex.getRequestURI().getRawQuery() == null ? "" : ex.getRequestURI().getRawQuery();
            if (forcedStatus != 0) {
                reply(ex, forcedStatus, forcedBody);
                return;
            }
            String body = route(method, path, q);
            if (body == null) {
                reply(ex, 404, "{\"message\":\"not found\"}");
            } else {
                reply(ex, 200, body);
            }
        });
        server.start();
        http = new ApacheHttpClient();
        String root = "http://127.0.0.1:" + server.getAddress().getPort();
        client = new AzureDevOpsClient(
                http, AzureDevOpsConfig.of("myorg", "My Project", "secret-pat").withBaseUrl(root + "/").withReleaseBaseUrl(root + "/vsrm"));
    }

    @AfterEach
    void stop() {
        http.close();
        server.stop(0);
    }

    private String route(String method, String path, String q) {
        String repo = PREFIX + "/git/repositories/repo1";
        if (path.equals(PREFIX + "/git/repositories")) {
            return "{\"count\":1,\"value\":[{\"id\":\"r1\",\"name\":\"repo1\",\"defaultBranch\":\"refs/heads/main\","
                    + "\"project\":{\"id\":\"p1\",\"name\":\"My Project\"},\"unknownField\":1}]}";
        }
        if (path.equals(repo + "/pullrequests")) {
            return "{\"value\":[" + pr() + "]}";
        }
        if (path.equals(repo + "/pullrequests/7")) {
            return pr();
        }
        if (path.equals(repo + "/pullrequests/7/iterations")) {
            return "{\"value\":[{\"id\":1,\"sourceRefCommit\":{\"commitId\":\"old\"},\"commonRefCommit\":{\"commitId\":\"old0\"}},"
                    + "{\"id\":2,\"sourceRefCommit\":{\"commitId\":\"" + HEAD + "\"},"
                    + "\"targetRefCommit\":{\"commitId\":\"tgt\"},\"commonRefCommit\":{\"commitId\":\"" + BASE + "\"}}]}";
        }
        if (path.equals(repo + "/pullrequests/7/iterations/2/changes")) {
            if (q.contains("%24skip=0") || q.contains("$skip=0")) {
                return "{\"changeEntries\":["
                        + "{\"changeType\":\"edit\",\"item\":{\"path\":\"/a.txt\"}},"
                        + "{\"changeType\":\"add\",\"item\":{\"path\":\"/new.txt\"}},"
                        + "{\"changeType\":\"delete\",\"item\":{\"path\":\"/gone.txt\"}},"
                        + "{\"changeType\":\"rename\",\"item\":{\"path\":\"/moved.txt\"},\"originalPath\":\"/orig.txt\"},"
                        + "{\"changeType\":\"edit\",\"item\":{\"path\":\"/dir\",\"isFolder\":true}}],\"nextSkip\":5}";
            }
            return "{\"changeEntries\":[{\"changeType\":\"edit\",\"item\":{\"path\":\"/page2.txt\"}}],\"nextSkip\":0}";
        }
        if (path.equals(repo + "/items")) {
            String version = q.replaceAll(".*versionDescriptor.version=([^&]+).*", "$1");
            String file = q.replaceAll(".*path=([^&]+).*", "$1");
            if (!q.contains("versionDescriptor.versionType=commit") || !q.contains("octetStream")) {
                return null;
            }
            return file.replace("%2F", "/") + "@" + version;
        }
        if (path.equals(repo + "/diffs/commits")) {
            return "{\"allChangesIncluded\":true,\"changes\":[{\"changeType\":\"edit\",\"item\":{\"path\":\"/x.txt\"}}]}";
        }
        if (path.equals(repo + "/pullrequests/7/threads")) {
            if (method.equals("POST")) {
                return "{\"id\":3,\"status\":\"active\",\"comments\":[{\"id\":1,\"content\":\"hi\"}]}";
            }
            return "{\"value\":[{\"id\":1,\"status\":\"active\",\"lastUpdatedDate\":\"2024-05-06T07:08:09Z\","
                    + "\"threadContext\":{\"filePath\":\"/a.txt\",\"rightFileStart\":{\"line\":4,\"offset\":1}},"
                    + "\"comments\":[{\"id\":1,\"parentCommentId\":0,\"content\":\"fix this\",\"commentType\":\"text\","
                    + "\"author\":{\"displayName\":\"Bob\"}}]},"
                    + "{\"id\":2,\"comments\":[{\"id\":1,\"content\":\"Bob voted 10\",\"commentType\":\"system\"}]}]}";
        }
        if (path.equals(repo + "/pullrequests/7/threads/3/comments") && method.equals("POST")) {
            return "{\"id\":2,\"parentCommentId\":1,\"content\":\"thanks\"}";
        }
        if (path.equals(repo + "/pullrequests/7/workitems")) {
            return "{\"count\":2,\"value\":[{\"id\":\"11\",\"url\":\"u\"},{\"id\":\"12\",\"url\":\"u\"}]}";
        }
        if (path.equals(PREFIX + "/wit/workitems")) {
            return "{\"count\":3,\"value\":[" + workItem(11) + ",null," + workItem(12) + "]}";
        }
        if (path.equals(PREFIX + "/wit/workitems/11")) {
            return workItem(11);
        }
        if (path.equals(PREFIX + "/wit/workItems/11/comments")) {
            return q.contains("continuationToken=t2")
                    ? "{\"comments\":[{\"id\":2,\"workItemId\":11,\"text\":\"second\"}]}"
                    : "{\"comments\":[{\"id\":1,\"workItemId\":11,\"text\":\"first\",\"createdBy\":{\"displayName\":\"Amy\"}}],"
                            + "\"continuationToken\":\"t2\"}";
        }
        if (path.equals(PREFIX + "/wit/workItems/11/updates")) {
            return "{\"count\":1,\"value\":[{\"id\":2,\"workItemId\":11,\"rev\":2,\"revisedBy\":{\"displayName\":\"Amy\"},"
                    + "\"fields\":{\"System.State\":{\"oldValue\":\"New\",\"newValue\":\"Active\"}}}]}";
        }
        if (path.equals(PREFIX + "/wit/workItems/11/revisions")) {
            return "{\"count\":1,\"value\":[" + workItem(11) + "]}";
        }
        if (path.equals(PREFIX + "/build/builds")) {
            return "{\"count\":1,\"value\":[" + build() + "]}";
        }
        if (path.equals(PREFIX + "/build/builds/42")) {
            return build();
        }
        if (path.equals(PREFIX + "/build/builds/42/timeline")) {
            return "{\"id\":\"t\",\"records\":[{\"id\":\"s1\",\"type\":\"Task\",\"name\":\"Compile\",\"state\":\"completed\","
                    + "\"result\":\"failed\",\"log\":{\"id\":9}}]}";
        }
        if (path.equals(PREFIX + "/build/builds/42/logs/9")) {
            return "line1\nline2";
        }
        if (path.equals("/vsrm/myorg/My%20Project/_apis/release/releases")) {
            return "{\"value\":[{\"id\":5,\"name\":\"Release-5\",\"status\":\"active\"}]}";
        }
        if (path.equals("/vsrm/myorg/My%20Project/_apis/release/releases/5")) {
            return "{\"id\":5,\"name\":\"Release-5\",\"releaseDefinition\":{\"id\":2,\"name\":\"Deploy\"},"
                    + "\"environments\":[{\"id\":1,\"name\":\"Prod\",\"status\":\"succeeded\"}]}";
        }
        return null;
    }

    private static String pr() {
        return "{\"pullRequestId\":7,\"title\":\"Fix\",\"status\":\"active\",\"isDraft\":true,"
                + "\"creationDate\":\"2024-05-06T07:08:09.1234567Z\",\"sourceRefName\":\"refs/heads/feature\","
                + "\"targetRefName\":\"refs/heads/main\",\"createdBy\":{\"displayName\":\"Amy\",\"uniqueName\":\"amy@x.com\"},"
                + "\"reviewers\":[{\"displayName\":\"Bob\",\"vote\":10}],\"repository\":{\"name\":\"repo1\"}}";
    }

    private static String workItem(int id) {
        return "{\"id\":" + id + ",\"rev\":2,\"fields\":{\"System.Title\":\"Task " + id + "\",\"System.State\":\"Active\","
                + "\"System.WorkItemType\":\"Bug\",\"System.AssignedTo\":{\"displayName\":\"Amy\",\"uniqueName\":\"a@x\"}},"
                + "\"relations\":[{\"rel\":\"ArtifactLink\",\"url\":\"vstfs:///Git/PullRequestId/p%2Fr%2F7\"}]}";
    }

    private static String build() {
        return "{\"id\":42,\"buildNumber\":\"20240506.1\",\"status\":\"completed\",\"result\":\"failed\","
                + "\"queueTime\":\"2024-05-06T07:00:00.5Z\",\"sourceBranch\":\"refs/heads/main\","
                + "\"definition\":{\"id\":3,\"name\":\"CI\"},\"requestedFor\":{\"displayName\":\"Amy\"}}";
    }

    private static void reply(com.sun.net.httpserver.HttpExchange ex, int status, String body) throws IOException {
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(status, b.length);
        ex.getResponseBody().write(b);
        ex.close();
    }

    @Test
    void sendsPatAsBasicAuthAndApiVersionAndEncodesProject() {
        var repos = client.repositories().list();
        assertThat(repos).hasSize(1);
        assertThat(repos.get(0).name()).isEqualTo("repo1");
        assertThat(repos.get(0).project().name()).isEqualTo("My Project");
        String expected = "Basic " + Base64.getEncoder().encodeToString(":secret-pat".getBytes(StandardCharsets.UTF_8));
        assertThat(authHeaders).containsOnly(expected);
        assertThat(requests.get(0)).isEqualTo("GET " + PREFIX + "/git/repositories?api-version=7.1");
    }

    @Test
    void parsesPullRequestAndSendsSearchCriteria() {
        List<PullRequest> list = client.pullRequests()
                .list("repo1", new com.company.sdk.azuredevops.PullRequestApi.Query("all", null, "refs/heads/main", 10, null));
        assertThat(list).hasSize(1);
        PullRequest pr = list.get(0);
        assertThat(pr.pullRequestId()).isEqualTo(7);
        assertThat(pr.isDraft()).isTrue();
        assertThat(pr.creationDate()).isNotNull();
        assertThat(pr.createdBy().displayName()).isEqualTo("Amy");
        assertThat(pr.reviewers().get(0).vote()).isEqualTo(10);
        String q = requests.get(0);
        assertThat(q).contains("searchCriteria.status=all", "searchCriteria.targetRefName=refs%2Fheads%2Fmain", "%24top=10");
        assertThat(q).doesNotContain("sourceRefName");
        assertThat(client.pullRequests().get("repo1", 7).title()).isEqualTo("Fix");
    }

    @Test
    void pullRequestChangesUseLatestIterationAndMergeBase() {
        PullRequestChanges changes = client.pullRequests().changes("repo1", 7);
        assertThat(changes.iteration().id()).isEqualTo(2);
        assertThat(changes.files()).extracting(FileChange::path)
                .containsExactly("/a.txt", "/new.txt", "/gone.txt", "/moved.txt", "/page2.txt"); // folder skipped, 2 pages
        assertThat(changes.files()).allSatisfy(f -> {
            assertThat(f.beforeCommit()).isEqualTo(BASE);
            assertThat(f.afterCommit()).isEqualTo(HEAD);
        });
    }

    @Test
    void fileVersionsReadBothSidesAndSkipMissingOnes() {
        var files = client.pullRequests().changes("repo1", 7).files();
        FileVersions edit = client.pullRequests().fileVersions("repo1", files.get(0));
        assertThat(edit.beforeText()).isEqualTo("/a.txt@" + BASE);
        assertThat(edit.afterText()).isEqualTo("/a.txt@" + HEAD);

        FileVersions added = client.pullRequests().fileVersions("repo1", files.get(1));
        assertThat(added.before()).isNull();
        assertThat(added.afterText()).isEqualTo("/new.txt@" + HEAD);

        FileVersions deleted = client.pullRequests().fileVersions("repo1", files.get(2));
        assertThat(deleted.beforeText()).isEqualTo("/gone.txt@" + BASE);
        assertThat(deleted.after()).isNull();

        FileVersions renamed = client.pullRequests().fileVersions("repo1", files.get(3));
        assertThat(renamed.beforeText()).isEqualTo("/orig.txt@" + BASE); // old path on the before side
        assertThat(renamed.afterText()).isEqualTo("/moved.txt@" + HEAD);
    }

    @Test
    void repositoryFileContentAndCompare() {
        assertThat(client.repositories().fileText("repo1", "/src/Main.java", GitVersion.commit("c1")))
                .isEqualTo("/src/Main.java@c1");
        var changes = client.repositories().compare("repo1", GitVersion.branch("main"), GitVersion.branch("dev"));
        assertThat(changes).hasSize(1);
        assertThat(changes.get(0).path()).isEqualTo("/x.txt");
        assertThat(requests.get(requests.size() - 1))
                .contains("baseVersion=main", "baseVersionType=branch", "targetVersion=dev", "targetVersionType=branch");
    }

    @Test
    void missingFileThrowsAzureDevOpsException() {
        assertThatThrownBy(() -> client.repositories().fileContent("repo1", "/x", GitVersion.branch("main")))
                .isInstanceOfSatisfying(AzureDevOpsException.class, e -> {
                    assertThat(e.errorCode().code()).isEqualTo("ADO_NOT_FOUND");
                    assertThat(e.downstreamStatusCode()).isEqualTo(404);
                    assertThat(e.getCause()).isInstanceOf(HttpStatusException.class);
                });
    }

    private AzureDevOpsException failWith(int status, String body) {
        forcedStatus = status;
        forcedBody = body;
        return (AzureDevOpsException) org.junit.jupiter.api.Assertions.assertThrows(
                AzureDevOpsException.class, () -> client.repositories().list());
    }

    @Test
    void mapsStatusToErrorCodeAndKeepsAzureTextOutOfUserMessage() {
        AzureDevOpsException e = failWith(
                401, "{\"message\":\"TF400813: secret internal text\",\"typeKey\":\"UnauthorizedRequestException\",\"errorCode\":0}");
        assertThat(e.errorCode().code()).isEqualTo("ADO_AUTH_FAILED");
        assertThat(e.upstreamMessage()).contains("TF400813");
        assertThat(e.upstreamType()).isEqualTo("UnauthorizedRequestException");
        assertThat(e.userMessage()).doesNotContain("TF400813");
        assertThat(failWith(403, "").errorCode().code()).isEqualTo("ADO_AUTH_FAILED");
        assertThat(failWith(429, "").errorCode().code()).isEqualTo("ADO_RATE_LIMITED");
        assertThat(failWith(500, "").errorCode().code()).isEqualTo("ADO_REQUEST_FAILED");
        assertThat(failWith(503, "").downstreamStatusCode()).isEqualTo(503);
    }

    @Test
    void toleratesNonJsonAndTruncatesLongMessages() {
        AzureDevOpsException html = failWith(500, "<html>sign in</html>");
        assertThat(html.upstreamMessage()).isNull();
        assertThat(failWith(500, "{not json").upstreamMessage()).isNull();
        String longText = "x".repeat(2000);
        assertThat(failWith(400, "{\"message\":\"" + longText + "\"}").upstreamMessage())
                .hasSize(500);
    }

    @Test
    void buildsListDetailTimelineAndLog() {
        List<Build> builds = client.builds().list(com.company.sdk.azuredevops.BuildApi.Query.forDefinition(3, 5));
        assertThat(builds.get(0).result()).isEqualTo("failed");
        assertThat(builds.get(0).definition().name()).isEqualTo("CI");
        assertThat(requests.get(0)).contains("definitions=3", "%24top=5");
        assertThat(client.builds().get(42).buildNumber()).isEqualTo("20240506.1");
        int logId = client.builds().timeline(42).records().get(0).log().id();
        assertThat(client.builds().logText(42, logId)).isEqualTo("line1\nline2");
    }

    @Test
    void releasesUseTheReleaseBaseUrl() {
        List<Release> list = client.releases().list(null, 10);
        assertThat(list.get(0).name()).isEqualTo("Release-5");
        assertThat(requests.get(0)).startsWith("GET /vsrm/myorg/My%20Project/_apis/release/releases");
        Release r = client.releases().get(5);
        assertThat(r.releaseDefinition().name()).isEqualTo("Deploy");
        assertThat(r.environments().get(0).status()).isEqualTo("succeeded");
    }

    @Test
    void readsThreadsAndTellsSystemCommentsApart() {
        var threads = client.pullRequests().threads("repo1", 7);
        assertThat(threads).hasSize(2);
        assertThat(threads.get(0).threadContext().filePath()).isEqualTo("/a.txt");
        assertThat(threads.get(0).threadContext().rightFileStart().line()).isEqualTo(4);
        assertThat(threads.get(0).comments().get(0).author().displayName()).isEqualTo("Bob");
        assertThat(threads.get(0).comments().get(0).isSystem()).isFalse();
        assertThat(threads.get(1).comments().get(0).isSystem()).isTrue();
    }

    @Test
    void createsGeneralAndFileAnchoredThreadsAndReplies() {
        var general = client.pullRequests().createThread("repo1", 7, "LGTM");
        assertThat(general.id()).isEqualTo(3);
        assertThat(requests.get(0)).startsWith("POST ").contains("/pullrequests/7/threads");
        assertThat(bodies.get(0)).contains("\"content\":\"LGTM\"", "\"status\":\"active\"", "\"commentType\":\"text\"");
        assertThat(bodies.get(0)).doesNotContain("threadContext").doesNotContain("null");

        client.pullRequests().createThread("repo1", 7, "rename", new com.company.sdk.azuredevops.model.FileLocation("/a.txt", 9, true));
        assertThat(bodies.get(1)).contains("\"filePath\":\"/a.txt\"", "\"rightFileStart\":{\"line\":9,\"offset\":1}");
        assertThat(bodies.get(1)).doesNotContain("leftFile").doesNotContain("null");

        var reply = client.pullRequests().reply("repo1", 7, 3, 1, "thanks");
        assertThat(reply.content()).isEqualTo("thanks");
        assertThat(requests.get(2)).startsWith("POST ").contains("/threads/3/comments");
        assertThat(bodies.get(2)).contains("\"parentCommentId\":1");
        assertThat(authHeaders).doesNotContainNull();
    }

    @Test
    void workItemsByIdBatchAndPullRequest() {
        var wi = client.workItems().get(11);
        assertThat(wi.title()).isEqualTo("Task 11");
        assertThat(wi.state()).isEqualTo("Active");
        assertThat(wi.type()).isEqualTo("Bug");
        assertThat(wi.assignedTo()).isEqualTo("Amy");
        assertThat(wi.relations().get(0).rel()).isEqualTo("ArtifactLink");
        assertThat(requests.get(0)).contains("%24expand=relations");

        var all = client.workItems().getAll(List.of(11, 99, 12));
        assertThat(all).extracting(w -> w.id()).containsExactly(11, 12); // omitted (null) entry skipped
        assertThat(requests.get(1)).contains("ids=11%2C99%2C12", "errorPolicy=omit");

        assertThat(client.workItems().forPullRequest("repo1", 7)).extracting(w -> w.id()).containsExactly(11, 12);
    }

    @Test
    void workItemCommentsFollowContinuationTokenOnPreviewApi() {
        var comments = client.workItems().comments(11);
        assertThat(comments).extracting(c -> c.text()).containsExactly("first", "second");
        assertThat(requests).allSatisfy(r -> assertThat(r).contains("api-version=7.1-preview.4"));
    }

    @Test
    void workItemHistory() {
        var updates = client.workItems().updates(11);
        assertThat(updates.get(0).revisedBy().displayName()).isEqualTo("Amy");
        assertThat(updates.get(0).fields().get("System.State").newValue()).isEqualTo("Active");
        assertThat(client.workItems().revisions(11)).hasSize(1);
    }

    @Test
    void configBuilderUsesDefaultsAndValidates() {
        AzureDevOpsConfig c = AzureDevOpsConfig.builder()
                .organization("o").project("p").pat("x").baseUrl("https://proxy.internal/ado/").build();
        assertThat(c.baseUrl()).isEqualTo("https://proxy.internal/ado"); // trailing slash removed
        assertThat(c.releaseBaseUrl()).isEqualTo(AzureDevOpsConfig.DEFAULT_RELEASE_BASE_URL);
        assertThat(c.apiVersion()).isEqualTo(AzureDevOpsConfig.DEFAULT_API_VERSION);
        assertThat(c.toBuilder().project("other").build().project()).isEqualTo("other");
        assertThatThrownBy(() -> AzureDevOpsConfig.builder().organization("o").project("p").build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("pat");
    }

    @Test
    void configNeverPrintsPat() {
        assertThat(AzureDevOpsConfig.of("o", "p", "topsecret").toString()).doesNotContain("topsecret");
        assertThatThrownBy(() -> AzureDevOpsConfig.of("o", "p", " ")).isInstanceOf(IllegalArgumentException.class);
    }
}
