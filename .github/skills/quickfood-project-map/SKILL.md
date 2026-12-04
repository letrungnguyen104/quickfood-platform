---
name: quickfood-project-map
description: Use when starting a QuickFood repository task, locating the owning service, or reconciling implementation with architecture documentation.
---

# QuickFood project map

## Establish the source of truth

1. Read `.github/skills/quickfood-code-conventions/SKILL.md` for naming, package, API, and testing conventions.
2. Inspect the target module's `pom.xml`, `src/main/java`, `src/main/resources`, and tests before deciding how to implement a change.
3. Use runtime configuration and code as the source of truth. The README and `QuickFood_Microservice_Architecture.md` include planned architecture; do not assume every documented service or integration is implemented.
4. Check `git status` before editing and preserve unrelated user changes.

## Current repository shape

The repository currently contains independent Maven modules: `api-gateway`, `auth-service`, `user-service`, `restaurant-service`, `menu-service`, `order-service`, and `media-service`. There is no root Maven aggregator; build and test the owning module with its wrapper.

Each service owns its data and code under its own module. Keep service boundaries intact; communicate through the existing API/client patterns unless the task explicitly adds another integration.

## Verify before assuming

- Check the module POM for its actual Java, Spring Boot, and dependency versions.
- Check application YAML and `docker-compose.yml` for actual ports and infrastructure. Do not rely on port numbers in architecture prose; gateway routes and module configs can differ.
- Kafka, Saga, and other architecture concepts in documentation are not proof of a running integration. Search the module's dependencies, configuration, and implementation before changing or describing them.
- Redis is present in the compose file, but only use it in a service after verifying that service has the required dependency and configuration.

## Scope discipline

Implement a feature in the owning module, preserving its package and API conventions. Touch gateway routes or another service only when the requested flow requires it, and keep all affected callers and tests consistent.
