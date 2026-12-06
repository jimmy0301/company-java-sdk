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
`sdk-web` uses it as the body of error responses.

Back to the [module index](../README.md).
