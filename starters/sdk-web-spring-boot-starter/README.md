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
Registers a `DefaultExceptionStatusMapper` and `GlobalExceptionHandler`, which return every error as an `ErrorResponse` (see [`sdk-web`](../../sdk-web/README.md)).

## Usage
Add the dependency; nothing else is needed. Controllers and services just throw, with no try-catch and no `ResponseEntity`.

```java
@GetMapping("/samples/{id}")
public SampleDto get(@PathVariable String id) {
    return sampleService.find(id);
}

// service
public SampleDto find(String id) {
    if (id.isBlank()) {
        throw new BadRequestException("SAMPLE_ID_REQUIRED", "Sample ID is required");
    }
    return repo.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("SAMPLE_NOT_FOUND", "Sample not found"));
}
```
The caller gets the status and body below, whether it is a frontend or another service:
```
HTTP 404
{ "code": "SAMPLE_NOT_FOUND", "message": "Sample not found", "traceId": "abc123", "timestamp": "2026-12-19T03:00:00Z" }
```

Calls to other services need no handling either. Pass a message to show instead of the default:
```java
httpClient.execute(request, SampleDto.class, "Failed to retrieve sample information");
```
If the downstream fails, the caller gets 502 (or 503/504 when the downstream or the client timed out), with that message.

Other cases:
- `@Valid` failures: 400, `code` `VALIDATION_FAILED`, `details` lists each field.
- Unexpected exceptions: 500, fixed message; the real cause is only in the logs.
- `IllegalArgumentException` is a 500. Throw `BadRequestException` for bad client input.
- `traceId` is filled in by the built-in `TraceIdFilter` (see below).

### Trace id and request logging
The starter registers two servlet filters, both before Spring Security so rejected requests are covered too.

**`TraceIdFilter`** (on by default) puts a trace id into the [MDC](https://www.slf4j.org/manual.html#mdc) (a per-thread map from SLF4J) under `trace-id-key` and echoes it in the `X-Trace-Id` response header. Error responses read the id from there. The id is taken from the request header only if it is up to 64 letters, digits, `.`, `-` or `_` (callers are untrusted, and it ends up in logs); otherwise a UUID is generated. If a tracing library already put a value under that key, it is kept. Add `%X{traceId}` to your log pattern to see it in every line.

**`RequestLoggingFilter`** (on by default) logs one INFO line per request after it finishes: method, path, status, time. Query strings and headers are never logged. Request bodies are logged only if you turn them on, at DEBUG (set the logger `com.company.sdk.web.RequestLoggingFilter` to DEBUG), for JSON, XML, text and form content, cut to `max-body-length`, with values of fields named like `password`, `token`, `secret` or `authorization` (plus your `mask-fields`) replaced by `***`. Masking goes by field name only, so use body logging for troubleshooting, not by default in production. A body is only available if the application read it; a request rejected before that has none. `/actuator/**` is excluded by default.

```yaml
company:
  sdk:
    web:
      trace-id-filter:
        enabled: true
        header: X-Trace-Id
      request-logging:
        enabled: true
        body: false
        max-body-length: 1024
        mask-fields: [idNumber]
        exclude-paths: [/actuator/**, /internal/**]
```
Define your own `TraceIdFilter` or `RequestLoggingFilter` bean to replace either one.

### Change a status
Define an `ExceptionStatusMapper` bean; the default one then backs off. For example, return 404 when Azure DevOps says not found:
```java
@Bean
ExceptionStatusMapper statusMapper() {
    ExceptionStatusMapper defaults = new DefaultExceptionStatusMapper();
    return e -> "ADO_NOT_FOUND".equals(e.errorCode().code()) ? 404 : defaults.resolve(e);
}
```

## Configuration
```yaml
company:
  sdk:
    web:
      enabled: true      # set false to turn it off
      trace-id-key: traceId   # MDC key copied into error responses
      # trace-id-filter and request-logging: see "Trace id and request logging"
```
It is skipped outside servlet web applications. Define your own `ExceptionStatusMapper` bean to change statuses, or your own `GlobalExceptionHandler` bean to replace the handler. If your project already has a `@RestControllerAdvice`, check that the two do not handle the same exceptions.

Back to the [module index](../../README.md).
