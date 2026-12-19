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
- `traceId` is read from the MDC key `traceId`. Your service has to put it there (tracing library or your own filter); without it the field is omitted.

### Put a traceId into the MDC
The handler only reads the trace id from the [MDC](https://www.slf4j.org/manual.html#mdc) (a per-thread map from SLF4J); something must put it there. If you already use a tracing library such as Micrometer Tracing, it does this for you. Otherwise a small filter is enough:
```java
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TraceIdFilter extends OncePerRequestFilter {

    private static final String HEADER = "X-Trace-Id";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String incoming = request.getHeader(HEADER);
        String traceId = incoming != null && !incoming.isBlank() ? incoming : UUID.randomUUID().toString();
        MDC.put("traceId", traceId);
        response.setHeader(HEADER, traceId);
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove("traceId");   // threads are reused, so always clean up
        }
    }
}
```
- The key must match `company.sdk.web.trace-id-key` (default `traceId`).
- To print it in every log line, add `%X{traceId}` to your log pattern, e.g. `logging.pattern.level: "%5p [%X{traceId}]"`.
- A trace id taken from a request header comes from the caller: accept it only from callers you trust, or limit its length and characters, because it ends up in your logs and responses.
- The MDC does not follow `@Async` or other threads you start; copy the value over yourself if you need it there.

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
```
It is skipped outside servlet web applications. Define your own `ExceptionStatusMapper` bean to change statuses, or your own `GlobalExceptionHandler` bean to replace the handler. If your project already has a `@RestControllerAdvice`, check that the two do not handle the same exceptions.

Back to the [module index](../../README.md).
