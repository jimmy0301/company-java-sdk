# sdk-azure-devops

Client for Azure DevOps Services (cloud), built on [`sdk-http-client`](../sdk-http-client/README.md). Reads repositories, pull requests, file contents, builds, release pipelines and work items. Authenticates with a PAT.

It is read-only with one exception: it can create PR comments (`createThread`, `reply`). Everything else is a GET. For Spring Boot, see [`sdk-azure-devops-spring-boot-starter`](../starters/sdk-azure-devops-spring-boot-starter/README.md).

## Dependency
```xml
<dependency>
  <groupId>com.company.sdk</groupId>
  <artifactId>sdk-azure-devops</artifactId>
</dependency>
```

## PAT scopes
Code (Read), Build (Read), Release (Read), Work Items (Read). Creating PR comments additionally needs Code (Read & Write). Keep the PAT out of source control (environment variable or secret store).

## Setup
```java
HttpClient http = new ApacheHttpClient();
AzureDevOpsConfig config = AzureDevOpsConfig.builder()
        .organization("my-org")
        .project("My Project")
        .pat(System.getenv("ADO_PAT"))
        .baseUrl("https://dev.azure.com")               // default; change for a proxy/gateway
        .releaseBaseUrl("https://vsrm.dev.azure.com")   // default; the release API is on another host
        .build();                                        // AzureDevOpsConfig.of(org, project, pat) is a shortcut
AzureDevOpsClient ado = new AzureDevOpsClient(http, config);
```
Both base URLs are configurable so you can go through a reverse proxy or gateway. `ado.forProject("other")` gives a client for another project of the same organization. The `HttpClient` you pass in is not closed by this class.

## Repositories and files
Repository can be given by name or id; a version is a branch, tag or commit.
```java
List<Repository> repos = ado.repositories().list();
String text = ado.repositories().fileText("repo1", "/src/Main.java", GitVersion.branch("main"));
byte[] bytes = ado.repositories().fileContent("repo1", "/logo.png", GitVersion.commit("abc123"));
List<GitItem> items = ado.repositories().listItems("repo1", "/src", GitVersion.branch("main"));
List<FileChange> changed = ado.repositories().compare("repo1", GitVersion.branch("main"), GitVersion.branch("dev"));
FileVersions v = ado.repositories().fileVersions("repo1", changed.get(0), GitVersion.branch("main"), GitVersion.branch("dev"));
```

## Pull requests
```java
List<PullRequest> prs = ado.pullRequests().list("repo1", PullRequestApi.Query.active());
PullRequest pr = ado.pullRequests().get("repo1", 7);

PullRequestChanges changes = ado.pullRequests().changes("repo1", 7);       // changed files, latest iteration
for (FileChange f : changes.files()) {
    FileVersions v = ado.pullRequests().fileVersions("repo1", f);          // before/after content
    // v.beforeText() is null for added files, v.afterText() for deleted ones
}
```
**About diffs:** Azure DevOps has no text-diff REST endpoint. The client returns the changed files and the file content on both sides (for a PR: the merge base and the PR source commit); computing the diff is up to you.

### Comments
```java
List<PullRequestThread> threads = ado.pullRequests().threads("repo1", 7);   // ThreadComment.isSystem() marks automatic events

// These WRITE to Azure DevOps:
ado.pullRequests().createThread("repo1", 7, "Looks good");                 // general comment
ado.pullRequests().createThread("repo1", 7, "Rename this", new FileLocation("/src/Main.java", 12, true)); // line of the new version
ado.pullRequests().reply("repo1", 7, threads.get(0).id(), threads.get(0).comments().get(0).id(), "Done");
```

## Work items
```java
WorkItem wi = ado.workItems().get(11);                                      // wi.title(), wi.state(), wi.assignedTo(), wi.relations()
List<WorkItem> linked = ado.workItems().forPullRequest("repo1", 7);         // items linked to a PR
List<WorkItem> many = ado.workItems().getAll(List.of(11, 12, 13));          // batched, unknown ids skipped
List<WorkItemComment> notes = ado.workItems().comments(11);                 // preview API 7.1-preview.4
List<WorkItemUpdate> history = ado.workItems().updates(11);                 // who changed which field, old -> new
List<WorkItem> snapshots = ado.workItems().revisions(11);
```

## Builds and releases
```java
List<Build> builds = ado.builds().list(BuildApi.Query.forDefinition(3, 10));
Timeline timeline = ado.builds().timeline(42);                              // stages / jobs / tasks
String log = ado.builds().logText(42, timeline.records().get(0).log().id());
List<ReleaseDefinitionRef> defs = ado.releases().definitions();
Release release = ado.releases().get(5);                                    // environments + status
```

## Errors
Failures surface as the `sdk-http-client` exceptions: `HttpStatusException` for 401/403/404 and other non-2xx, `HttpClientException` for connection problems.

## Not included yet
Editing or resolving PR threads, WIQL search, work item writes, triggering builds or releases, rate-limit handling, continuation-token paging for build and PR lists (use `top`/`skip`).

Back to the [module index](../README.md).
