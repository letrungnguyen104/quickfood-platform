---
name: maven-test-workflow
description: Use when choosing, running, or diagnosing build and test commands for a QuickFood Maven module.
---

# QuickFood Maven test workflow

## Select the right build

Each service can build with its Maven Wrapper. To run several modules together, use the root reactor with Java 21:

```powershell
mvn -pl order-service -am test
```

Use `.\api-gateway\mvnw.cmd` in place of `mvn` from the root when needed. For a standalone test run, open the service directory and run `.\mvnw.cmd test`.

## Keep verification focused

- Run a targeted test class first when the change is localized:

  ```powershell
  mvn -pl order-service -am '-Dtest=*ContractTest' -Dsurefire.failIfNoSpecifiedTests=false test
  ```

- Then run `.\mvnw.cmd test` for the changed module when time and required infrastructure allow.
- For cross-service changes, run every affected module. CI runs `*ContractTest` without external databases.
- Inspect test code and application profiles to identify database, Redis, or other infrastructure requirements before interpreting startup failures.

## Report results accurately

Distinguish compilation failures, test assertion failures, environment/infrastructure failures, and tests not run. Do not hide a failure by skipping tests or treating a failed dependency call as a pass.
