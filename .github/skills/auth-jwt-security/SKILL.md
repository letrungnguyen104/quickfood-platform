---
name: auth-jwt-security
description: Use when changing authentication, authorization, password handling, JWT issuance or validation, OTP, refresh tokens, or auth-service security configuration.
---

# QuickFood authentication and JWT

## Inspect the existing flow

Start with `auth-service`'s `SecurityConfig`, `JwtAuthenticationFilter`, `JwtTokenProvider`, `AuthService`, request/response DTOs, and existing tests. Verify current behavior before changing it; do not assume the gateway or other services validate tokens in the same way.

## Preserve security properties

- Keep credentials, JWT signing keys, OTPs, and refresh tokens out of source, logs, error responses, and test output. Use the existing configuration mechanism and avoid adding secret values to YAML or examples.
- Use the configured `PasswordEncoder` for password storage and verification; never store or compare raw passwords.
- Validate JWT signature, expiry, and required claims before treating a request as authenticated. Do not trust role or identity values supplied in request bodies when they should come from authenticated claims.
- Preserve stateless request handling and the existing public endpoint allowlist unless the task specifically changes access policy. For a new endpoint, decide and test whether it is public or authenticated.
- Treat refresh tokens and OTPs as sensitive credentials. Preserve their expiry, single-use/revocation, and rate-limit behavior where implemented; inspect storage and lifecycle code before modifying them.
- Avoid logging token strings or passwords. Return generic client-facing auth errors where revealing account state would be unsafe, while retaining useful non-secret diagnostics.

## Tests and configuration

Add focused tests for both allowed and denied behavior when changing security rules, token parsing, password logic, or credential lifecycle. Check development and production configuration for consistency without copying secrets between profiles.

Run the auth module's focused tests first, then `.\mvnw.cmd test` from `auth-service` when practical.
