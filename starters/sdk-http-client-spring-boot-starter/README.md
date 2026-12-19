# sdk-http-client-spring-boot-starter

Spring Boot 4 auto-configuration for [`sdk-http-client`](../../sdk-http-client/README.md). Wiring only; the HTTP logic lives in the library.

## Dependency
```xml
<dependency>
  <groupId>com.company.sdk</groupId>
  <artifactId>sdk-http-client-spring-boot-starter</artifactId>
</dependency>
```
It brings in `sdk-http-client`.

## Usage
Inject `HttpClient`:
```java
@Service
class UserGateway {
    private final HttpClient http;
    UserGateway(HttpClient http) { this.http = http; }

    User find(long id) {
        return http.get("https://api.internal/users/" + id, User.class).body();
    }
}
```
See the library README for the request/response API, errors and retry.

## Configuration
All optional; values shown are the defaults.
```yaml
company:
  sdk:
    http-client:
      enabled: true
      connect-timeout: 3s
      response-timeout: 10s
      connection-request-timeout: 2s
      max-connections: 200
      max-connections-per-route: 50
      max-retries: 0          # retry is off by default; idempotent methods only
      retry-backoff: 200ms
      logging:
        enabled: true         # adds LoggingInterceptor (method, URL, status, time)
        request-body: false   # also log request bodies at DEBUG (see below)
        max-body-length: 1024 # longest body logged, in characters
        mask-fields: [idNumber, cardNo]   # extra field names to mask, besides the built-in ones
```

Request body logging is off by default. When on, bodies are logged at DEBUG (set the logger `com.company.sdk.http.LoggingInterceptor` to DEBUG), only for JSON, XML, text and form content, cut to `max-body-length`, with the values of fields named like `password`, `token`, `secret`, `apiKey` or `authorization` replaced by `***`. Built-in names: password, passwd, pwd, secret, client_secret, token, access/refresh/id token, api key, authorization, pat, credential(s). `mask-fields` adds your own; names match exactly (not as a substring) and ignore case. The masking goes by field name only, so other sensitive data in a body is still logged: use it for troubleshooting, not by default in production.

## What it registers
| Bean | Behavior |
|---|---|
| `HttpClient` | `ApacheHttpClient` built from the properties |
| `JsonCodec` | Uses your `ObjectMapper` bean (Jackson 3, as Spring Boot provides) if there is one |

Override any bean by defining your own (`@ConditionalOnMissingBean`). Your own `HttpInterceptor` beans are added to the client automatically. Set `company.sdk.http-client.enabled=false` to turn it all off.

Back to the [module index](../../README.md).
