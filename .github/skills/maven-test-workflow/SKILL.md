---
name: maven-test-workflow
description: Use when choosing, running, or diagnosing build and test commands for a QuickFood Maven module.
---

# QuickFood Maven test workflow

## Select the right build

There is no root Maven aggregator. Each module has its own `pom.xml` and Maven wrapper. Run commands from the module directory in PowerShell:

```powershell
Set-Location .\order-service
.\mvnw.cmd test
```

Replace `order-service` with the changed module (`api-gateway`, `auth-service`, `user-service`, `restaurant-service`, `menu-service`, or `media-service`). For compilation without executing tests, use `.\mvnw.cmd -DskipTests package` only when that is the required check; do not present it as a test pass.

## Keep verification focused

- Run a targeted test class first when the change is localized:

  ```powershell
  .\mvnw.cmd -Dtest=OrderServiceApplicationTests test
  ```

- Then run `.\mvnw.cmd test` for the changed module when time and required infrastructure allow.
- For changes spanning modules, run tests in every affected module. Do not assume a root-level `mvn test` works.
- Inspect test code and application profiles to identify database, Redis, or other infrastructure requirements before interpreting startup failures.

## Report results accurately

Distinguish compilation failures, test assertion failures, environment/infrastructure failures, and tests not run. Do not hide a failure by skipping tests or treating a failed dependency call as a pass.
