---
name: cross-service-integration
description: Use when a QuickFood feature calls another service, changes API Gateway routing, or introduces asynchronous events or distributed workflow behavior.
---

# QuickFood cross-service integration

## Map the flow first

- Trace the request or event from gateway to owning service and inspect the actual route, service URL configuration, client interface, DTO, and error handling.
- Check both caller and callee modules, plus compose/runtime configuration. Verify ports and paths from configuration rather than architecture prose.
- Preserve database-per-service: exchange data through APIs or explicitly configured messaging, never by directly reading another service's database.

## Synchronous calls

- Reuse the existing HTTP client style in the caller (for example, OpenFeign where already configured) and its URL property. Do not hard-code environment-specific hosts.
- Define and validate a stable response contract. Handle downstream timeouts, unavailable services, non-success responses, and missing data explicitly; do not interpret a failed call as a valid empty result.
- Consider idempotency, retry safety, timeout bounds, and transaction scope before adding retries or wrapping remote calls in a database transaction.
- Update gateway routes only when the public request path needs a new route; keep route path and destination consistent with the target service configuration.

## Events and distributed workflows

- Verify that the target module actually includes a broker dependency, producer/consumer configuration, topic definitions, and runtime broker. Documentation describing Kafka or Saga is not evidence that these are available.
- If adding messaging, define event payloads as versionable contracts, make consumers idempotent, and define retry/dead-letter and failure behavior. Avoid publishing an event before the database state it represents is durable; use an outbox or another explicitly reliable approach when required by the task.
- Model order/payment workflow state changes and compensations explicitly. Do not claim cross-service atomicity; document eventual-consistency behavior and test success, duplicate delivery, and failure paths.

## Verification

Test the caller's mapping of downstream success and failure with a mocked client. For infrastructure-backed integration tests, state any broker/database prerequisites and run them only when the configured environment is available.
