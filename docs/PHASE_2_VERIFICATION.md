# Phase 2 verification report

**Functionally verified on 2026-12-29. Security remediation and formal sign-off remain pending.**

This checkpoint on `development/phase-2-finalization` preserves the implementation reviewed against parent revision `257642189e9a18884734ddb1224e0c0e907dc0c9`. The results below record that review. Dependency databases change over time.

## Scope

Phase 2 covers the Flyway V1 identity and workspace schema, system status, one-time administrator setup, controlled registration, login, refresh, logout, current session, role enforcement, user administration and workspace settings. The frontend includes setup and authentication screens, in-memory access tokens, refresh-cookie restoration, protected and role-based routes and the application shell.

Later phases cover Demo Mode, observability, incidents, AI, integrations, later migrations, CI/CD and remaining container hardening. These were outside this review.

## Verification results

Tests and builds ran from isolated copies of the pending sources. The frontend copy included the local npm setting enforcing normal peer dependency resolution.

| Check | Result |
| --- | --- |
| Backend `mvn package` | Build succeeded, 19 tests passed with zero failures, errors or skips |
| MySQL 8.4 Testcontainers | Ran successfully, included in the 19 tests |
| Frontend `npm ci --no-audit --no-fund` | 369 packages installed on Node 22.13.1 |
| `npm test` | Vitest 4.1.12 passed all 20 tests across six files |
| `npm run lint` | ESLint exited successfully |
| `npm run build` | Vite 6.4.6 transformed 103 modules |
| `npm audit --omit=dev` | Zero findings |
| `npm audit` | Two high-severity development findings |
| Maven dependency list checked against OSV | 83 distinct advisory IDs |
| `git diff --check` | Passed |

The build produced 0.84 kB HTML, 17.93 kB CSS and 247.55 kB JavaScript. Gzip sizes were 0.47, 4.12 and 77.37 kB respectively. npm warned about deprecated whatwg-encoding and unsupported ESLint 9.39.5. Mockito warned about dynamic agent attachment on future JDKs.

### Backend test breakdown

| Suite | Passed |
| --- | ---: |
| MySqlMigrationIntegrationTests | 1 |
| JwtServiceTests | 4 |
| SetupAndAuthIntegrationTests | 6 |
| UserManagementRbacIntegrationTests | 3 |
| PulseOpsApplicationTests | 1 |
| StartupEnvironmentValidatorTests | 4 |

### Implementation findings and limits

- Refresh rotation takes a pessimistic write lock. Under two simultaneous requests, one rotation succeeded and replay detection revoked both session tokens.
- Administrator changes lock the workspace settings row. Concurrent demotions left one active administrator. Both concurrency regressions used H2. MySQL concurrency remains unverified. Bounded waits would help diagnose future locking regressions.
- Production startup rejects blank or missing database passwords, the case-sensitive CHANGE_ME prefix and insecure refresh cookies. The prefix check covers the documented placeholder convention. Compose defaults secure cookies to true while the local HTTP template explicitly disables them.
- Testcontainers 2.0.5 is test-scoped. The Docker-dependent test can skip when Docker is unavailable. It ran here and checked V1 application, Flyway validation, tables, columns, constraints, indexes and the initial workspace singleton. Earlier verification recorded MySQL 8.4.13 and a Flyway compatibility warning for versions above 8.1. Passing this test does not certify all MySQL behavior.
- Earlier Compose validation recorded a healthy backend connected to MySQL. This review did not repeat the Compose smoke test.
- A second HTTP 401 after refresh clears the frontend session and notifies listeners once. Initialization surfaces unexpected system-status and session failures while treating unauthorized restoration as signed out. A previous initialization error may reappear after logout because successful login does not explicitly reset it.

## Frontend dependency findings

The reviewed upgrade moved Vitest and its mocker from 2.1.9 to 4.1.12, Vite from 5.4.21 to 6.4.6 and esbuild from 0.21.5 to 0.25.12. It removed tinypool and vite-node, explicitly declared Testing Library DOM and picomatch, and switched the configuration import to vitest/config. The six earlier tooling findings were absent.

The full audit flagged jsdom and its dependency parse5 7.3.0 for one underlying [denial-of-service advisory](https://github.com/advisories/GHSA-wp8c-jm64-5g84). npm reported two high findings and no critical, moderate or low findings. Its proposed jsdom 29.1.1 upgrade is a breaking change. Verify Node and test compatibility before adopting a fix. No automatic fix was applied.

## Backend dependency findings

Resolved Maven package names and versions from `mvn dependency:list` were checked against the [OSV batch API](https://api.osv.dev/v1/querybatch) for both manifests.

| Revision | Dependencies checked | Packages with matches | Distinct advisory IDs |
| --- | ---: | ---: | ---: |
| Parent | 111 | 20 | 82 |
| Checkpoint | 126 | 21 | 83 |

The additional match was test-scoped [commons-lang3 3.17.0](https://github.com/advisories/GHSA-j288-q9x7-2f5v). The other affected versions were already present. Shared IDs count once in the distinct total. Version matches require applicability review before drawing conclusions about exploitability.

| Artifact | Version | Scope | Matches |
| --- | --- | --- | ---: |
| tomcat-embed-core | 10.1.48 | compile | 20 |
| spring-webmvc | 6.2.12 | compile | 14 |
| jackson-databind | 2.19.2 | compile | 12 |
| spring-security-web | 6.5.6 | compile | 5 |
| jackson-core | 2.19.2 | compile | 4 |
| spring-data-commons | 3.5.5 | compile | 4 |
| spring-web | 6.2.12 | compile | 3 |
| spring-expression | 6.2.12 | compile | 3 |
| spring-security-core | 6.5.6 | compile | 3 |
| logback-core | 1.5.20 | compile | 3 |
| spring-boot-autoconfigure | 3.5.7 | compile | 2 |
| spring-boot-starter-actuator | 3.5.7 | compile | 2 |
| micrometer-core | 1.15.5 | compile | 2 |
| spring-boot | 3.5.7 | compile | 1 |
| spring-boot-actuator-autoconfigure | 3.5.7 | compile | 1 |
| spring-beans | 6.2.12 | compile | 1 |
| spring-core | 6.2.12 | compile | 1 |
| log4j-api | 2.24.3 | compile | 1 |
| jjwt-impl | 0.12.6 | runtime | 1 |
| assertj-core | 3.27.6 | test | 1 |
| commons-lang3 | 3.17.0 | test | 1 |

## Repository and credential review

The initial review covered 21 modified and seven untracked files, with no staged changes or tracked deletions. The tracked diff contained 681 additions and 389 deletions. The implementation, tests, dependency manifests, npm lockfile, configuration and documentation belong together in the baseline.

No apparent live credentials were found in the changes. Compose references environment variables. Authentication and migration tests use synthetic fixtures. Lockfile downloads use the public npm registry. This inspection covered pending changes only, excluding historical revisions.

- Leave `frontend/.npmrc` untracked. Its only setting, `legacy-peer-deps=false`, matches npm's default.
- Exclude the four generated Vitest upgrade and validation records under `frontend/.tsupgrader/` and the PowerShell module analysis cache created during inspection.
- Keep build outputs, local environment files and dependency directories outside version control.

## Before formal sign-off

Review runtime applicability and compatible fixes for Spring, Spring Security, Tomcat, Jackson and the other matched components. Address the new test dependency and jsdom findings. Repeat both audits, the complete test suites, MySQL verification, lint and builds after remediation. Record residual risks and verification results before reconsidering sign-off.
