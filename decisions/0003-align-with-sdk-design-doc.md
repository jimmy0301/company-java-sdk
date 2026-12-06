# 0003 – Align structure and naming with the SDK design doc

- Date: 2026-12-06
- Status: accepted

## Decision
Follow `docs/chatgpt-java-sdk-design-discussion.md` layout: parent `company-java-sdk-parent`, groupId `com.company.sdk`, modules `sdk-bom`, `sdk-core`, `sdk-http-client`, `sdk-web`, and Spring Boot wiring in `starters/*-spring-boot-starter`. Packages are `com.company.sdk.*`.
`com.company.sdk` and `sdk-*` are the doc's placeholders; replace with the real groupId before the first release.

## Supersedes
Naming in 0001 (`common-*`, `com.example`). The rest of 0001 still holds (BOM, Java 21, `${revision}`, framework-free root).

## sdk-web split
`sdk-web` keeps the Spring Web code (`GlobalExceptionHandler`) with an optional `spring-web` dependency and no Spring Boot. `starters/sdk-web-spring-boot-starter` registers it via `@AutoConfiguration` (servlet apps only, `@ConditionalOnMissingBean`, `company.sdk.web.enabled`).

## Open
Pipeline, ArchUnit and API-compat checks are not done yet.
