# AGENTS.md

## Task
Build a Task Catalog REST service using Kotlin + Spring Boot + Reactor in service layer only.
Always follow `.cursor/rules/rules.mds` as the source of truth.

## Stack & Architecture
- Kotlin, Spring Web MVC, Project Reactor, JdbcClient, native SQL, Flyway.
- Layers: `controller -> service -> repository` (strict separation).
- Repository is synchronous; no reactive types there.
- Forbidden: JPA, Hibernate, EntityManager, ORM.

## Domain
- Task fields: `id`, `title`, `description?`, `status`, `createdAt`, `updatedAt`.
- TaskStatus: `NEW`, `IN_PROGRESS`, `DONE`, `CANCELLED`.

## API
- `POST /api/tasks`
- `GET /api/tasks?page&size&status?` (sort by `createdAt DESC`)
- `GET /api/tasks/{id}`
- `PATCH /api/tasks/{id}/status` (update only status + `updatedAt`)
- `DELETE /api/tasks/{id}` (`204 No Content`)

## Data & Validation
- Use DTOs for request/response; do not expose entities.
- Validate title: `@NotBlank`, `@Size(min = 3, max = 100)`.
- SQL rules: explicit columns, native SQL only, `LIMIT/OFFSET`, optional status filter.

## Service Reactor Rules
- Public service methods return `Mono`/`Flux`.
- Wrap blocking repository calls with:
  `Mono.fromCallable { ... }.subscribeOn(Schedulers.boundedElastic())`
- Do not use `.block()` or blocking code inside `Mono.just(...)`.

## Errors
- Centralized handling with `@RestControllerAdvice`.
- `TaskNotFoundException` must map to `404 Not Found`.

## Testing (TDD first)
- Follow red -> green -> refactor for each feature.
- Service unit tests: create, getById, not found, updateStatus, delete, list with paging/filter.
- Controller tests: status codes, validation, `404` behavior.
- Recommended tools: JUnit 5, Mockito, StepVerifier.

## Quality Bar
- Follow SOLID + KISS, keep code readable, remove unused code.
- Done when endpoints work, constraints are met, and tests pass (`mvn test` / `./mvnw test`).

