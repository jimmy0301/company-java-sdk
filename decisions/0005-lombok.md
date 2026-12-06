# 0005 – Lombok as a compile-time-only dependency

- Date: 2026-12-06
- Status: accepted

## Decision
Lombok 1.18.48 (same as Spring Boot 4.2.0's BOM) is declared once in the parent as a `provided` dependency, so every module can use it and no consumer inherits it. `lombok.config` adds `@Generated` to generated code.
Applied so far only to the two `@ConfigurationProperties` classes (`@Getter`/`@Setter`). Immutable data stays as records; no `@Data`/`@Builder` on public API types.

## Why
Removes boilerplate getters/setters in starters without adding a runtime dependency to the published artifacts.
