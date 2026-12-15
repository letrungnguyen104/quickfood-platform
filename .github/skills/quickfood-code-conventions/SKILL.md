---
name: quickfood-code-conventions
description: Use when writing or reviewing QuickFood Java code and you need its naming, package, API, layering, persistence, error-handling, or testing conventions.
---

# QuickFood code conventions

First inspect the target module and follow its established implementation if it differs from an example or recommendation here.

## Naming

- Java classes, interfaces, enums, and annotations use `PascalCase`; methods and variables use `camelCase`; constants use `UPPER_SNAKE_CASE`.
- Java package names are lowercase, for example `com.quickfood.orderservice.dto.request`.
- Enum constants use `UPPER_SNAKE_CASE`.
- Database tables use plural `snake_case`; columns use `snake_case`; primary keys are generally `id`; foreign keys use `{table}_id`.
- Database indexes use `idx_{table}_{column}` and unique constraints use `uq_{table}_{column}`.
- API paths use lowercase kebab-case; query parameters and JSON fields use `camelCase`.
- Branches follow `{type}/{short-description}`. Commit messages follow `{type}: {message}` and are written in English.

## Package organization

Use the owning service's existing package structure. Common responsibilities include:

- `config`: application, security, and infrastructure configuration.
- `controller`: HTTP request/response handling.
- `dto/request`, `dto/response`, `dto/common`: API input, output, and module-local shared types.
- `entity`, `enums`: persistence entities and domain enumerations.
- `repository`: Spring Data persistence access.
- `service`: business logic and transaction boundaries.
- `mapper`: entity/DTO conversions, commonly MapStruct where already configured.
- `exception`: business exceptions and centralized REST error handling.
- `security`: authentication and authorization implementation.
- `event/producer`, `event/consumer`: messaging components, only when implemented and configured in the module.
- `constant`, `util`, `validator`, `filter`, `interceptor`: add only when the feature needs them and they fit local patterns.

Do not create every suggested package by default. Keep each service's code and data ownership separate.

## Layer responsibilities

- Controllers accept HTTP input, apply request validation, delegate to services, and format the response. Keep business logic out of controllers and do not call repositories directly from them.
- Request DTOs use action/resource names such as `CreateOrderRequest` or `UpdateUserRequest`. Apply Jakarta Validation constraints (`@NotNull`, `@NotBlank`, `@NotEmpty`, `@Size`, `@Pattern`, `@Min`, and related constraints) as appropriate; use `@Valid` for nested DTOs and at controller boundaries.
- Response DTOs use names such as `OrderResponse`, contain only fields meant for the client, and must not expose JPA entities.
- Keep `ApiResponse` and `ApiProblem` in each service's `dto/common` package. Keep `BusinessException`, `ErrorCode`, and `GlobalExceptionHandler` in its `exception` package. Use the OpenAPI contract and contract tests to keep the wire format consistent.
- Services own business rules, validation that requires domain state, repository orchestration, and transactions. Use concrete business exceptions for expected failures.
- Repositories extend the appropriate Spring Data interface, use derived query names for straightforward queries, and reserve explicit `@Query` for cases that need it.
- Use MapStruct when the module already depends on and configures it; follow its existing mapper conventions. Do not add a mapper dependency just to comply with an aspirational example.

## Persistence

- Map JPA entities explicitly with `@Entity` and `@Table`; use explicit column names when needed to preserve the database naming convention.
- Use the established ID strategy and lifecycle/auditing approach in the module. Do not add auditing annotations or schema behavior without verifying the required configuration.
- Use enum persistence and relationships consistently with neighboring entities.
- Never return an entity directly from a REST controller.
- Do not create cross-service foreign-key/database access patterns; each service owns its database.

## Dependency injection and transactions

- Prefer constructor injection, using Lombok `@RequiredArgsConstructor` where it is already used by the module. Avoid field injection with `@Autowired`.
- Put transaction boundaries on service methods, not controllers.
- Use `@Transactional(readOnly = true)` for read-only operations when it matches the local design; use `@Transactional` for writes.
- Be deliberate about remote calls inside a transaction; avoid holding transactions open across slow or unreliable network calls unless the existing behavior requires it.

## Validation, responses, and errors

- Apply field-level Jakarta Validation to request DTOs and business-level validation in the service or an existing validator.
- Follow the response contract in `docs/openapi.yaml`. Send errors as `application/problem+json` with an `errors` array. Include each validation violation with its field, machine-readable code, and message. Keep field extraction in the service's local `ValidationErrorMapper`.
- Let each service's MVC advice handle its exceptions. Use the security or Gateway handler for errors produced by those layers.
- Raise specific not-found, authorization, or business exceptions. Do not silently return null, empty data, or success-shaped fallback responses for failures.
- Preserve existing endpoint paths, response JSON, and status behavior unless the task explicitly changes the API; update callers and tests when a contract change is intended.

## Logging and code organization

- Use the logging approach already present in the module, commonly SLF4J with Lombok `@Slf4j`.
- Log useful business-flow context at `info`, exceptional but recoverable conditions at `warn`, and errors at `error`.
- Never log passwords, tokens, secrets, or other credentials.
- Keep one top-level class per file. Prefer focused methods and classes; the former guideline recommends roughly 30 lines per method and 300 lines per class as maintainability targets, not strict build limits.
- Use Lombok only where consistent with neighboring code and keep generated behavior clear.

## Testing

- Add unit tests for service business rules, repository integration tests for persistence behavior, and controller tests (for example with MockMvc) for HTTP contracts when relevant.
- Name test methods `{methodName}_{scenario}_{expectedResult}`, for example `createOrder_validRequest_shouldReturnOrderResponse`.
- Cover meaningful success and failure cases, including validation, missing records, and domain constraints affected by the change.
- Run the most focused tests for each changed module and report infrastructure limitations separately from code/test failures.

## End-to-end feature flow

For a typical REST feature, trace and test the actual module flow:

1. Controller receives and validates a request DTO.
2. Service enforces business rules and owns the transaction.
3. Mapper converts between DTOs and entities if the module uses one.
4. Repository persists or loads data from the owning service's database.
5. Service maps the result to a response DTO.
6. Controller returns the module's established response shape.
7. Centralized error handling maps expected failures to the module's established HTTP/error contract.

Only publish events or call other services when that integration is present or is explicitly part of the task. Documentation or examples alone do not prove an integration exists.
