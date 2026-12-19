# sdk-web

Spring Web building blocks. It depends on `spring-web` only (as an `optional` dependency), not on Spring Boot, so you must have Spring Web on your classpath yourself.

In a Spring Boot app use [`sdk-web-spring-boot-starter`](../starters/sdk-web-spring-boot-starter/README.md), which registers the pieces for you.

## Dependency
```xml
<dependency>
  <groupId>com.company.sdk</groupId>
  <artifactId>sdk-web</artifactId>
</dependency>
```

## Contents
### `GlobalExceptionHandler`
A `@RestControllerAdvice` that turns every exception into the same `ErrorResponse` body ([`sdk-core`](../sdk-core/README.md)), whoever the caller is (frontend or another service):
```json
{ "code": "SAMPLE_NOT_FOUND", "message": "Sample not found", "traceId": "abc123", "timestamp": "2026-12-19T03:00:00Z" }
```
| Exception | Status | `code` |
|---|---|---|
| `ApiException` (and subclasses) | 400 / 401 / 403 / 404 / 409 by error type | the exception's code |
| `OutboundException` (HTTP client, Azure DevOps) | see below | the exception's code |
| Bean validation (`@Valid`) | 400 | `VALIDATION_FAILED`, with `details` per field |
| Unreadable request body | 400 | `MALFORMED_REQUEST_BODY` |
| Spring MVC errors (404, 405, 415...) | their own status | `NOT_FOUND`, `METHOD_NOT_ALLOWED`, `UNSUPPORTED_MEDIA_TYPE`, else `HTTP_<status>` |
| Spring Security `AccessDeniedException` / `AuthenticationException` thrown inside a controller call (e.g. `@PreAuthorize`) | 403 / 401 | `FORBIDDEN` / `UNAUTHENTICATED`, fixed message |
| Anything else | 500 | `INTERNAL_ERROR`, fixed message |

Failures thrown by Spring Security's own filters (before the request reaches a controller) never reach this handler; configure its `AuthenticationEntryPoint` and `AccessDeniedHandler` if you want them in the same format. Only `userMessage()` is returned. Technical messages, causes and downstream response bodies stay in the logs (ERROR with stack trace for 5xx, WARN without for 4xx). `traceId` is read from the MDC key `traceId` and left out if absent.

**`IllegalArgumentException` is no longer treated as a 400**: it usually signals a bug, so it is a 500. Throw `BadRequestException` for bad client input.

### `ExceptionStatusMapper`
Decides the status for an `SdkException`. The default (`DefaultExceptionStatusMapper`) does not pass a downstream's status on to your callers: for failures calling another service, a downstream 503 gives 503, 504 gives 504, and everything else (401, 403, 404, 500...) gives 502, so a downstream 401 cannot make a frontend think the user's session expired. Without a downstream status it uses the error type (pool exhausted 503, timeout 504, other 502). Provide your own implementation to change this, e.g. to return 404 for `ADO_NOT_FOUND`.

### `TraceIdFilter` and `RequestLoggingFilter`
Servlet filters (`OncePerRequestFilter`), ordered before Spring Security. `TraceIdFilter(mdcKey, headerName)` sets the MDC trace id used by the error responses; `RequestLoggingFilter(logBody, maxBodyChars, maskFields, excludePaths)` logs method, path, status and time per request, and optionally masked request bodies at DEBUG. Without Spring Boot, register them yourself. Details and settings: [`sdk-web-spring-boot-starter`](../starters/sdk-web-spring-boot-starter/README.md).

### Extending the handler
To answer more exceptions in the same format, either add your own `@RestControllerAdvice` with `@Order(Ordered.HIGHEST_PRECEDENCE)` (without it the built-in catch-all may win), or subclass `GlobalExceptionHandler`, register the subclass as a bean (the built-in one then backs off) and use `respond(status, code, message, details)`, which also fills in the `traceId`:
```java
@RestControllerAdvice
public class AppExceptionHandler extends GlobalExceptionHandler {

    public AppExceptionHandler(ExceptionStatusMapper mapper, WebProperties props) {
        super(mapper, props.getTraceIdKey());
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> handleLock(OptimisticLockingFailureException e) {
        return respond(409, "CONCURRENT_UPDATE", "The data was changed by someone else", null);
    }
}
```
`WebProperties` comes from the starter; without it, pass the trace id key yourself.

Without Spring Boot, register the handler yourself: `new GlobalExceptionHandler(mapper, "traceId")` as a bean or `@Import`.

Back to the [module index](../README.md).
