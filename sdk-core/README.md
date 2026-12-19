# sdk-core

Framework-free basics shared by the other modules. No Spring, no third-party runtime dependencies. Keep it small: only things that several modules really need belong here.

## Dependency
```xml
<dependency>
  <groupId>com.company.sdk</groupId>
  <artifactId>sdk-core</artifactId>
</dependency>
```

## Contents
### `Result<T>`
A minimal success/failure wrapper (a record: `success`, `data`, `message`).
```java
Result<User> ok = Result.ok(user);
Result<Void> failed = Result.fail("name is required");

if (!failed.success()) {
    log.warn(failed.message());
}
```

### Exceptions and `ErrorResponse`
Every SDK exception extends `SdkException`, which has an `ErrorCode` (`code()`, `defaultMessage()`, `type()`) and two messages: `getMessage()` is technical (for logs), `userMessage()` is safe to return to API consumers (the custom message if given, otherwise the code's default).

Two branches, deliberately **not** related to each other:

| Branch | Meaning | Examples |
|---|---|---|
| `OutboundException` | A call from this service to another system failed. Carries `downstreamStatusCode()`. | `HttpClientException`, `AzureDevOpsException` |
| `ApiException` | Our own API reports an error. Thrown by business code. | `BadRequestException`, `UnauthorizedException`, `ForbiddenException`, `ResourceNotFoundException`, `ConflictException` |

```java
throw new ResourceNotFoundException("SAMPLE_NOT_FOUND", "Sample not found");
throw new ApiException(ErrorType.CONFLICT, "NAME_TAKEN", "Name is already used");
```
A downstream status does not decide our status: that is the job of the web layer ([`sdk-web`](../sdk-web/README.md)).

`ErrorResponse` is the one error body: `code`, `message`, `details` (field errors), `traceId`, `timestamp`; null fields are left out of the JSON. `Result<T>` is unchanged and is no longer used for errors.

### `BodyMasker`
Masks the values of sensitive fields (password, token, secret, api key, authorization..., plus names you add) in JSON or form-encoded text before logging: `new BodyMasker(List.of("idNumber")).mask(text)`. By field name only; other sensitive data is not detected. Used by the HTTP client's and the web filter's body logging.

### Extending exceptions
**A one-off business error**: use `ApiException` with an ad-hoc code, no new class needed.
```java
throw new ApiException(ErrorType.CONFLICT, "NAME_TAKEN", "Name is already used");
```

**A set of named business errors**: define an enum of codes and, if you like, your own exception (a domain exception). The HTTP status comes from the `ErrorType` (`CONFLICT` gives 409).
```java
public enum OrderErrorCode implements ErrorCode {
    ORDER_NOT_FOUND(ErrorType.NOT_FOUND, "Order not found"),
    ORDER_ALREADY_PAID(ErrorType.CONFLICT, "Order is already paid");

    private final ErrorType type;
    private final String defaultMessage;

    OrderErrorCode(ErrorType type, String defaultMessage) {
        this.type = type;
        this.defaultMessage = defaultMessage;
    }

    public String code() { return name(); }
    public String defaultMessage() { return defaultMessage; }
    public ErrorType type() { return type; }
}

public class OrderException extends ApiException {
    public OrderException(OrderErrorCode code) { super(code); }
}

throw new OrderException(OrderErrorCode.ORDER_ALREADY_PAID);
```

**A new downstream client**: write an error-code enum (prefix the codes with your module, like `HTTP_` or `ADO_`) and extend `OutboundException`. Pass the downstream HTTP status and a technical message for the logs; leave the custom user message `null` to use the default.
```java
public class PaymentGatewayException extends OutboundException {
    PaymentGatewayException(int downstreamStatus, String technical, Throwable cause) {
        super(PaymentErrorCode.PAY_REQUEST_FAILED, technical, null, downstreamStatus, cause);
    }
}
```
`sdk-web` then answers 503/504 as they are and 502 for anything else. Do not extend `HttpClientException`: it can only be subclassed inside `sdk-http-client`.

**Other statuses or exceptions**: to change which status an error gets, or to answer exceptions that are not `SdkException`s, see [`sdk-web`](../sdk-web/README.md) (`ExceptionStatusMapper`, your own `@RestControllerAdvice`). `ErrorType` is a fixed enum in this module: for a status class it does not cover (such as 429), map the error code in your own `ExceptionStatusMapper`, or add a value here.

Back to the [module index](../README.md).
