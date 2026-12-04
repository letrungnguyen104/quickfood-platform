---
name: spring-microservice-feature
description: Use when implementing or changing a REST endpoint, business rule, persistence model, or other Spring Boot feature in a QuickFood service.
---

# QuickFood Spring service feature

## Before editing

- Read `.github/skills/quickfood-code-conventions/SKILL.md`, then identify the owning service and read nearby controller, DTO, service, repository, mapper, exception, and test code. Follow the local implementation when it differs from the conventions.
- Read the module's POM and configuration before adding dependencies, persistence behavior, or external calls.

## Implementation pattern

- Keep responsibilities separated: controller handles HTTP and request validation; service owns business rules and transaction boundaries; repository handles persistence; mapper converts between entities and DTOs.
- Use request/response DTOs at API boundaries; do not expose JPA entities directly.
- Use constructor injection (`@RequiredArgsConstructor` where it matches neighboring code), Jakarta validation on request DTOs, and `@Valid` at controller boundaries.
- Put write transactions and read-only transactions at the service layer as appropriate. Do not hold a database transaction open around slow remote calls without checking the existing design and failure behavior.
- Reuse the service's response wrapper, error codes, exception handler, and mapper. Report expected errors explicitly; do not silently return success-shaped defaults.
- Preserve existing endpoint paths and response shapes unless the task explicitly changes the API; update affected callers and tests together.

## Data and API safety

- Respect database-per-service ownership. Do not query or mutate another service's tables.
- Validate business constraints in the service even when request fields have validation annotations.
- Keep monetary calculations in `BigDecimal`; do not use floating-point types for prices or totals.
- Handle missing records and invalid state transitions through the service's established business exceptions.
- Add focused tests for the changed behavior, especially validation, not-found, and business-rule cases that apply.

## Verification

Run the owning module's targeted tests and, when practical, its full Maven test phase using that module's `mvnw.cmd`. See `maven-test-workflow` for commands.
