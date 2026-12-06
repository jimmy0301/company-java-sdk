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
A `@RestControllerAdvice` that turns an `IllegalArgumentException` into HTTP 400 with a `Result.fail(message)` body (`Result` is in [`sdk-core`](../sdk-core/README.md)).
```json
{ "success": false, "data": null, "message": "name is required" }
```
Without Spring Boot, register it yourself (component scan or `@Import(GlobalExceptionHandler.class)`).

Back to the [module index](../README.md).
