# sdk-web-spring-boot-starter

Spring Boot 4 auto-configuration for [`sdk-web`](../../sdk-web/README.md). Wiring only.

## Dependency
```xml
<dependency>
  <groupId>com.company.sdk</groupId>
  <artifactId>sdk-web-spring-boot-starter</artifactId>
</dependency>
```
It brings in `sdk-web`. Use it in servlet web applications.

## What it does
Registers `GlobalExceptionHandler`, which turns an `IllegalArgumentException` into HTTP 400 with a `Result.fail(message)` body.

## Configuration
```yaml
company:
  sdk:
    web:
      enabled: true      # set false to turn it off
```
It is skipped outside servlet web applications. Define your own `GlobalExceptionHandler` bean to replace it.

Back to the [module index](../../README.md).
