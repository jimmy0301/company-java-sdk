# company-java-sdk

Multi-module Maven common library for internal teams (Java 21, Spring Boot 4.2.0). Pure-Java modules work in any project; each has an optional Spring Boot starter that only does wiring. Every module has its own README with usage; this page is the index.

## Modules
| Module | What it is | Docs |
|---|---|---|
| `sdk-bom` | Bill of Materials: one import aligns all module versions | [README](sdk-bom/README.md) |
| `sdk-core` | Framework-free basics (`Result`, exceptions, `ErrorResponse`) | [README](sdk-core/README.md) |
| `sdk-http-client` | HTTP client on Apache HttpClient 5: pooling, timeouts, interceptors, JSON, opt-in retry | [README](sdk-http-client/README.md) |
| `sdk-azure-devops` | Azure DevOps Services client: repositories, PRs and comments, files, builds, releases, work items | [README](sdk-azure-devops/README.md) |
| `sdk-web` | Spring Web building blocks (`GlobalExceptionHandler`, `ExceptionStatusMapper`) | [README](sdk-web/README.md) |
| `sdk-http-client-spring-boot-starter` | Auto-configures `HttpClient` from `company.sdk.http-client.*` | [README](starters/sdk-http-client-spring-boot-starter/README.md) |
| `sdk-azure-devops-spring-boot-starter` | Auto-configures `AzureDevOpsClient` from `company.sdk.azure-devops.*` | [README](starters/sdk-azure-devops-spring-boot-starter/README.md) |
| `sdk-web-spring-boot-starter` | Registers the exception handler in servlet apps | [README](starters/sdk-web-spring-boot-starter/README.md) |

Dependencies point one way: starters depend on libraries, libraries depend on `sdk-core` or `sdk-http-client`, never the reverse.

## Which one do I add?
| I have | Add |
|---|---|
| Plain Java, need HTTP calls | `sdk-http-client` |
| Spring Boot 4, need HTTP calls | `sdk-http-client-spring-boot-starter` |
| Plain Java, need Azure DevOps | `sdk-azure-devops` |
| Spring Boot 4, need Azure DevOps | `sdk-azure-devops-spring-boot-starter` |
| Spring Boot 4 web app, uniform error responses | `sdk-web-spring-boot-starter` |

## Use in a project
Import the BOM once, then add modules without versions:
```xml
<dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>com.company.sdk</groupId>
      <artifactId>sdk-bom</artifactId>
      <version>0.1.0-SNAPSHOT</version>
      <type>pom</type>
      <scope>import</scope>
    </dependency>
  </dependencies>
</dependencyManagement>
<dependencies>
  <dependency><groupId>com.company.sdk</groupId><artifactId>sdk-http-client</artifactId></dependency>
</dependencies>
```
`com.company.sdk` is a placeholder groupId; replace it with the real one before the first release.

## Development
- Lombok (`provided` scope, version aligned with Spring Boot 4.2.0) is available in every module and is not passed on to consumers. Config is in `lombok.config`. Prefer records for immutable data; use Lombok for mutable classes such as `@ConfigurationProperties`.
- Architecture decisions are recorded in [`decisions/`](decisions/); the original design discussion is in [`docs/`](docs/chatgpt-java-sdk-design-discussion.md).
- Exceptions: one `SdkException` base with an error code and a safe `userMessage()`; failures calling others are `OutboundException`s, our own API errors are `ApiException`s. Libraries only describe errors; the web layer picks the HTTP status. See [`decisions/0006`](decisions/0006-exception-model.md).
- When you add a module: register it in the root `pom.xml` and `sdk-bom`, write its README, and add a row to the table above.

## Build / release
```bash
mvn clean verify                   # requires JDK 21
mvn install                        # local repo
mvn -Drevision=1.0.0 deploy        # needs nexus-releases / nexus-snapshots in ~/.m2/settings.xml
```
Replace the placeholder Nexus URLs in the root `pom.xml` `distributionManagement`. There is no CI pipeline yet.
