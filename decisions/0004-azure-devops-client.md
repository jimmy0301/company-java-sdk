# 0004 – sdk-azure-devops: read-only client, PAT, no computed diff

- Date: 2026-12-06
- Status: accepted

## Decision
- New modules `sdk-azure-devops` (pure Java, on `sdk-http-client`) and `starters/sdk-azure-devops-spring-boot-starter`.
- Scope: read-only. Repositories, pull requests (list/get/iterations/changed files/threads), file content, branch/commit compare, builds (list/get/timeline/logs), release definitions and releases, work items (get, batch, linked to a PR, comments, updates/revisions).
- The only writes are `PullRequestApi.createThread` and `reply` (PAT needs Code Read & Write). Every other call is a GET. Work items are never written.
- Work item comments use the preview api-version `7.1-preview.4` (the endpoint has no GA version).
- Model records use `Integer`, not `int`: Jackson 3 fails on a missing/null primitive, and Azure DevOps omits fields freely.
- Target: Azure DevOps Services (cloud). `baseUrl` and `releaseBaseUrl` (vsrm host) are configurable, which covers reverse proxy/gateway setups. No HTTP forward-proxy support was added to `sdk-http-client`.
- Auth: PAT only (Basic auth, `:PAT` base64). `AzureDevOpsConfig.toString()` masks the PAT.
- Diff: Azure DevOps has no text-diff endpoint. The API returns the changed-file list plus both versions' content; it does not compute a diff and adds no diff library. PR "before" = `commonRefCommit` (merge base), "after" = `sourceRefCommit` of the iteration.
- API version defaults to 7.1, configurable.

## Why
Matches how the web UI works (change list + content of both sides) without adding a dependency; callers choose their own diff tool.

## Notes
Tests run against a fake JDK `HttpServer`; request paths and JSON shapes were written from the REST docs and have not been run against a real organization. Not covered: editing/resolving PR threads, work item search (WIQL) and writes, build/release triggering, `Retry-After`/rate-limit handling, continuation-token paging for builds/PR lists (use `top`/`skip`).
