# 0001 – Multi-module + BOM, Java 21, private Nexus

- Date: 2026-12-06
- Status: accepted

## Decision
common-lib is a multi-module Maven repo: `common-bom`, `common-core` (no framework deps), `common-web` (Spring, optional dep). Java 21. Published to a private Nexus/Artifactory. CI-friendly versions via `${revision}` + flatten-maven-plugin.

## Why
Consumers pick only the modules they need and get aligned versions through the BOM; core stays framework-free.

## Update – Spring Boot 4.2.0
- Date: 2026-12-06
- Spring Boot baseline is 4.2.0 (imported as BOM only in `common-web/pom.xml`; the root pom manages JUnit/AssertJ only), not 3.5.x.
- Only `common-web` uses Spring (as an `optional` dependency); `common-core` stays framework-free.
- Verified the build on JDK 17 with enforcer skipped; full verification still requires JDK 21.
- Rule: a module pulls in Spring Boot only when it needs it; the root pom stays framework-free.
