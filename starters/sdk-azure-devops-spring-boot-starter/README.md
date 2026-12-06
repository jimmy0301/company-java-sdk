# sdk-azure-devops-spring-boot-starter

Spring Boot 4 auto-configuration for [`sdk-azure-devops`](../../sdk-azure-devops/README.md). Wiring only.

## Dependency
```xml
<dependency>
  <groupId>com.company.sdk</groupId>
  <artifactId>sdk-azure-devops-spring-boot-starter</artifactId>
</dependency>
```
It brings in `sdk-azure-devops` and [`sdk-http-client-spring-boot-starter`](../sdk-http-client-spring-boot-starter/README.md), which provides the `HttpClient` bean it needs.

## Configuration
```yaml
company:
  sdk:
    azure-devops:
      organization: my-org     # the client is only created when this is set
      project: My Project
      pat: ${ADO_PAT}          # keep the PAT out of Git
      base-url: https://dev.azure.com               # change for a proxy/gateway
      release-base-url: https://vsrm.dev.azure.com
      api-version: "7.1"
      enabled: true
```

## Usage
```java
@Service
class PrReviewService {
    private final AzureDevOpsClient ado;
    PrReviewService(AzureDevOpsClient ado) { this.ado = ado; }
}
```
See the library README for everything the client can do. Define your own `AzureDevOpsClient` bean to replace the auto-configured one.

Back to the [module index](../../README.md).
