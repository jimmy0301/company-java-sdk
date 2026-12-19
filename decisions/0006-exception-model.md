# 0006 – Exception model: Outbound vs Inbound, one error format

- Date: 2026-12-19
- Status: accepted

## Decision
- `sdk-core` has one base, `SdkException`, with an `ErrorCode` (`code()`, `defaultMessage()`, `type()`) and two messages: `getMessage()` is technical, `userMessage()` is safe for API consumers (custom message if given, else the code's default).
- Two branches that do not inherit from each other: `OutboundException` (we called someone and it failed; has `downstreamStatusCode()`) and `ApiException` (our own API reports an error; `BadRequestException`, `UnauthorizedException`, `ForbiddenException`, `ResourceNotFoundException`, `ConflictException`). The split is by where the error happens, not by whether the caller is a frontend or a backend.
- Each module defines its codes as an enum implementing `ErrorCode` (`HttpErrorCode`, `AzureDevOpsErrorCode`), with a module prefix.
- Libraries only describe what happened. The web layer (`ExceptionStatusMapper`, overridable) chooses our HTTP status. Default for outbound failures: downstream 503 → 503, 504 → 504, anything else (incl. 401/403/404/500) → 502.
- All errors use one body, `ErrorResponse` (`code`, `message`, `details`, `traceId`, `timestamp`). Only `userMessage()` is returned; technical messages, causes and downstream bodies stay in logs.
- Callers can override the user message per call: `execute(request, type, customErrorMessage)`. It never changes code or status.
- Azure DevOps non-2xx answers become `AzureDevOpsException`; Azure's own text is kept in `upstreamMessage()`/`upstreamType()`, not in `userMessage()`.

## Why
Passing a downstream 401 straight through makes a frontend log the user out although the user did nothing wrong; downstream details are also not our API contract. Keeping status policy in one overridable place avoids every module deciding on its own.

## Consequences
- `IllegalArgumentException` is no longer mapped to 400 (now 500); use `BadRequestException`.
- A downstream 404 returns 502 unless the service translates it (or overrides the mapper).
- `sdk-azure-devops` no longer throws `HttpStatusException`; `HttpClientException` is abstract; `sdk-http-client` depends on `sdk-core`.
- Not done: `DomainException`, `ErrorMessageResolver`, `ConstraintViolationException`, i18n.
- The Azure DevOps error body format is not verified against live responses; parsing is tolerant.
