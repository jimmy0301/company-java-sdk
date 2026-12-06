# sdk-http-client

Synchronous HTTP client for plain Java and Spring Boot, built on Apache HttpClient 5. Apache types never appear in the public API. Features: shared connection pool, three timeouts, interceptors, JSON through a pluggable codec, opt-in retry.

For Spring Boot, add [`sdk-http-client-spring-boot-starter`](../starters/sdk-http-client-spring-boot-starter/README.md) instead; it wires everything below from `application.yml`.

## Dependency
```xml
<dependency>
  <groupId>com.company.sdk</groupId>
  <artifactId>sdk-http-client</artifactId>
</dependency>
```
Needs Java 21. Jackson 3 (`tools.jackson`) comes in transitively for JSON.

## Quick start
```java
try (HttpClient client = new ApacheHttpClient()) {
    // GET -> String / byte[] / DTO
    HttpResponse<String> r = client.get("https://api.internal/users/1", String.class);
    User user = client.get("https://api.internal/users/1", User.class).body();

    // POST: String and byte[] are sent as-is; any other object is sent as JSON
    HttpResponse<Created> created = client.post("https://api.internal/users", new NewUser("amy"), Created.class);

    // DELETE returns HttpResponse<Void>
    client.delete("https://api.internal/users/1");
}
```
Create one client and share it: it owns a connection pool. Close it on shutdown.

## Request builder
For headers, multi-value query parameters or a per-request timeout:
```java
HttpRequest request = HttpRequest.get("https://api.internal/search")   // get / post / put / patch / delete
        .query("tag", "a").query("tag", "b")            // ?tag=a&tag=b
        .header("Authorization", "Bearer " + token)     // same name accumulates
        .responseTimeout(Duration.ofSeconds(3))
        .build();
HttpResponse<String> r = client.execute(request, String.class);

HttpRequest copy = request.toBuilder().header("X-Trace", "1").build();  // start from an existing request
```
Other methods: `HttpRequest.builder("HEAD", url)`.

## Configuration
```java
HttpClientConfig config = HttpClientConfig.builder()   // starts from the defaults
        .connectTimeout(Duration.ofSeconds(3))
        .responseTimeout(Duration.ofSeconds(10))
        .connectionRequestTimeout(Duration.ofSeconds(2))   // wait for a pooled connection
        .maxConnections(200).maxConnectionsPerRoute(50)
        .maxRetries(0)                                     // 0 = no retry (default)
        .build();
HttpClient client = new ApacheHttpClient(config, List.of(new LoggingInterceptor()));
```
| Setting | Default |
|---|---|
| connectTimeout | 3 s |
| responseTimeout | 10 s |
| connectionRequestTimeout | 2 s |
| maxConnections / per route | 200 / 50 |
| maxRetries / retryBackoff | 0 / 200 ms |

## Error handling
| Situation | Exception |
|---|---|
| Non-2xx response | `HttpStatusException`: `statusCode()`, `response().headers()`, `bodyAsString()` (error codes are often in the body) |
| Timeout | `HttpTimeoutException` |
| Connection / DNS / I/O failure | `HttpClientException` (the parent of the two above) |

```java
try {
    client.post(url, payload, Result.class);
} catch (HttpStatusException e) {
    log.warn("rejected {}: {}", e.statusCode(), e.bodyAsString());
} catch (HttpClientException e) {
    // timeout or connection failure
}
```
Errors are never turned into `null` or swallowed.

## Retry (off by default)
Set `maxRetries` above 0 to enable it. It only applies to idempotent methods (GET, PUT, DELETE) and to I/O errors or 502/503/504 responses, with a growing delay (`retryBackoff` x attempt). POST and PATCH are never retried, to avoid duplicate transactions.

## Interceptors
Implement `HttpInterceptor` to add headers (e.g. a correlation ID) or record metrics. `LoggingInterceptor` logs method, URL, status and elapsed time only, never headers or bodies.
```java
HttpInterceptor correlation = new HttpInterceptor() {
    @Override public HttpRequest beforeRequest(HttpRequest r) {
        return r.withHeader("X-Correlation-Id", MDC.get("cid"));
    }
};
```

## JSON
`JacksonJsonCodec` (Jackson 3, package `tools.jackson`, the version Spring Boot 4 uses) is the default. Pass your own `JsonCodec`, or your own `tools.jackson.databind.ObjectMapper` via `new JacksonJsonCodec(mapper)`, as the third constructor argument of `ApacheHttpClient`.

## Not included yet
Proxy and custom TLS settings, multipart, async calls, circuit breaker, rate limiting, metrics.

Back to the [module index](../README.md).
