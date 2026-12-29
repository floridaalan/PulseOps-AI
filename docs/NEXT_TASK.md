# NEXT TASK — Phase 2A: Backend Dependency Security Assessment and Remediation

**Status:** Assigned; implementation begins only when the user instructs Codex to execute this file.
**Branch:** `development/phase-2-finalization`
**Baseline checkpoint:** `2fd33383bf68b20757a4958c3197b257c97b408b`
**Owner:** Codex in VS Code; ChatGPT reviews GitHub changes; user approves commits and merges.
**Scope:** Backend dependency security and compatibility. Do **not** begin Phase 3 or frontend upgrades in this task.

## Context
The 2026-12-29 checkpoint verified backend `mvn package` with 19/19 tests passing, including one MySQL Testcontainers migration test. Its OSV-based assessment found **83 distinct advisory IDs** among 21 of 126 resolved Maven dependencies, versus 82 among 20 of 111 in the prior baseline. These are *version-to-advisory matches*, not proof of exploitability. The new match involved test-scoped `commons-lang3:3.17.0`. At the checkpoint, Spring Boot parent is `3.5.7`, Java target is 21, JJWT is `0.12.6`, Testcontainers BOM is `2.0.5`, MySQL target is 8.4 LTS.

## Work order
1. Confirm branch/commit/working tree. Preserve the untracked `frontend/.npmrc`. Read `AGENTS.md`, `docs/ARCHITECTURE.md`, `docs/DEVELOPMENT_PLAN.md`, `docs/PHASE_2_VERIFICATION.md`, `backend/pom.xml`, and the relevant test/security configurations.
2. Inspect the resolved runtime and test dependency trees and identify supported, published **compatible** security-fix versions using authoritative project release notes, dependency management BOM data and advisory/fixed-version information. Do not assume the latest version is compatible.
3. Build a concise findings matrix for the highest-priority runtime dependencies (Tomcat, Spring MVC/Web/Core, Spring Security, Jackson, Spring Boot, Spring Data, Logback, Micrometer, JJWT) and test-only dependencies (commons-lang3, AssertJ, Testcontainers). For each: baseline version, relevant advisory ID(s) and severity where available, applicability assessment or unknown, fixed version, proposed resolution and rationale. Clearly separate confirmed vulnerabilities from unassessed matches. Compare to the checkpoint rather than presenting raw counts alone.
4. Prefer a supported Spring Boot **3.5.x maintenance upgrade** and its managed transitive dependency versions if it addresses applicable findings. Do not jump to Spring Boot 4 or Java upgrades in this task. Keep Spring Security modules aligned; avoid arbitrary BOM overrides. Preserve MySQL 8.4 compatibility and Testcontainers Docker API functionality.
5. Implement narrowly scoped, justified changes to `backend/pom.xml` (and backend code/tests only if strictly required for compatibility). Do not run or apply indiscriminate auto-fixes. When a safe fix is unavailable, document a residual risk/mitigation instead of forcing an incompatible upgrade.
6. Run `mvn dependency:tree`, `mvn package` and the MySQL Testcontainers migration test with Docker available, if possible. Repeat the backend advisory assessment with a documented method and date. Report any skipped tests explicitly. If tooling/network limitations prevent a reliable audit, say so and supply precise rerun commands.
7. Update `docs/PROGRESS_REPORT.md` with the matrix, exact commands/results, before/after counts, residual risks, changed files and recommended Phase 2B work. Keep any changes to other documents minimal and factual. Do not claim Phase 2 security sign-off yet.

## Acceptance criteria
- Existing identity/setup/JWT refresh/RBAC APIs and behavior remain intact.
- All backend tests, including the Docker-dependent MySQL test, pass with **zero skips** when Docker is available; otherwise mark the Docker check unverified.
- No unjustified major framework upgrades, hidden dependency downgrades, secrets, or changes to `main`.
- The advisory assessment is reproducible, scope-aware and uses fixed-version evidence; exact advisory count reduction is not the sole success criterion.
- A report exists with actionable remaining work.

## Stop condition
After implementation, verification and report updates, **stop before commit/push**. Show a concise summary of changed files, test and audit results, risks, and request explicit user approval to commit and push.
