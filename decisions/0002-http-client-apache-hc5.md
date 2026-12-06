# 0002 – sdk-http-client: Apache HttpClient 5, own API, retry off by default

- Date: 2026-12-06
- Status: accepted

## Decision
- `sdk-http-client` is built on Apache HttpClient 5 (classic, sync) instead of JDK `java.net.http`. No Apache types appear in the public API (`HttpClient`, `HttpRequest`, `HttpResponse`).
- API: `HttpClient.get/post/put/patch(url, [body], Class<T>)` returning `HttpResponse<T>` (String/byte[]/Void/DTO), over a low-level `execute(HttpRequest, Class<T>)`; a higher-level REST client can be layered on later.
- Non-2xx -> `HttpStatusException` (keeps status, headers, body). Connection/DNS/I/O -> `HttpClientException`; timeouts -> `HttpTimeoutException`.
- Retry is **off by default** (was 2). When enabled: only GET/PUT/DELETE, on I/O errors and 502/503/504. POST/PATCH are never retried (duplicate-transaction risk).
- JSON via pluggable `JsonCodec`; `JacksonJsonCodec` uses Jackson 3 (`tools.jackson`, regular dependency; version in the parent is kept equal to Spring Boot 4.2.0's jackson-bom, 3.1.8).
- `LoggingInterceptor` logs method/URL/status/elapsed only, never headers or bodies.
- Spring Boot wiring lives in `starters/sdk-http-client-spring-boot-starter` (properties prefix `company.sdk.http-client`, `@ConditionalOnMissingBean`). Azure pipeline is deferred.

## Why
Better pooling/timeout/TLS/proxy control for later P1 features; error model preserves internal-API error bodies. Source: `docs/chatgpt-java-sdk-design-discussion.md` §9 (ChatGPT's suggestions, adopted selectively).

## Notes
Tests use the JDK built-in `HttpServer` (no WireMock). Verified on JDK 17 with enforcer skipped; full verification needs JDK 21.
