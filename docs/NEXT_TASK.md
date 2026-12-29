# NEXT TASK — Phase 2C: Backend Residual Security Assessment

**Status:** Assigned; execution begins only when the user instructs Codex to execute this file.
**Branch:** `development/phase-2-finalization`
**Approved Phase 2B checkpoint:** `27e416ecc1c90e9f6df76cc145cbaacceaf0912b`
**Phase 2A checkpoint:** `ff5b9207c55de8654ad0abaa3640bc23de172cbf`
**Owner:** Codex in VS Code; ChatGPT reviews GitHub changes; user approves commits and merges.
**Scope:** Assessment, verification, documentation, and migration feasibility only. No framework migration or application remediation is authorized.

Act as a senior Spring Boot architect, application security engineer, and dependency maintenance specialist.

## 1. Repository context

- Repository: https://github.com/floridaalan/PulseOps-AI
- Phase 2A and Phase 2B: committed and pushed.
- Java 21; MySQL 8.4 LTS; Spring Boot 3.5.16; Spring Security 6.5.11; Spring Framework 6.2.19; JJWT 0.12.6; Testcontainers 2.0.5.
- Backend baseline: 19 passing tests, including the MySQL migration test.
- Frontend baseline: 20 passing tests; both npm security audits reported zero findings.
- Previous backend audit: 10 remaining distinct advisory IDs, not confirmed exploitable vulnerabilities.
- Phase 2 security sign-off remains pending; Phase 3 has not started.

Read `AGENTS.md`, `docs/ARCHITECTURE.md`, `docs/DEVELOPMENT_PLAN.md`, `docs/CONFIGURATION.md`, `docs/PHASE_2_VERIFICATION.md`, `docs/PROGRESS_REPORT.md`, `docs/REVIEW.md`, the backend POM, and relevant source/test/configuration files. The review register may contain historical status; use verified Git history and progress evidence for the current checkpoint.

## 2. Mandatory restrictions

- Keep local and remote `main` unchanged; work exclusively on the approved development branch.
- Preserve `frontend/.npmrc` exactly, including its untracked status; never print, stage, overwrite, or expose its contents.
- Do not expose credentials or commit secrets.
- Do not commit or push without separate explicit user approval.
- Do not start Phase 3.
- Do not modify frontend dependencies, backend dependencies, source code, test files, database migrations, Docker configuration, or APIs.
- Do not migrate Spring Boot, Spring Framework, Spring Security, or JJWT without separate approval.
- Do not introduce paid enterprise dependencies or private Maven repositories.
- Do not disable security controls, suppress advisories, weaken tests, or use forced dependency upgrades.
- Do not install unnecessary large tools or Playwright browsers.
- Preserve all Phase 2A and Phase 2B verification evidence.
- Follow the repository safety rules: no destructive Git operations, history rewriting, or discarding local changes.

## 3. Preflight verification

If the local branch has not received this work order, synchronize only by a safe fast-forward after checking the working tree. Stop for unexpected tracked changes or divergence; do not reset, stash, rebase, or overwrite user changes.

```powershell
git branch --show-current
git status --short --branch
git rev-parse HEAD
git fetch origin
git rev-list --left-right --count HEAD...origin/development/phase-2-finalization
git merge-base --is-ancestor 27e416ecc1c90e9f6df76cc145cbaacceaf0912b HEAD
git log -5 --oneline
java -version
mvn.cmd -version
node --version
docker info --format "{{.ServerVersion}}"
```

Confirm the Phase 2B checkpoint is in the current branch history and is on the remote branch. Record starting SHA, local and remote main references, tool versions, and the SHA-256 hash of `frontend/.npmrc` for later comparison without exposing its contents. Require Java 21, compatible Node 22 (Phase 2B verified Node 22.13.1), and Docker availability for full verification. Stop or clearly report incomplete verification for environment incompatibilities.

## 4. Reproduce the backend dependency audit

From backend:

```powershell
mvn.cmd -B -ntp dependency:tree "-DoutputFile=target/phase2c.tree"
```

Reproduce the OSV audit method documented in the Phase 2A progress report. Validate complete dependency parsing (including any classifiers or other formats not covered by the original parser), API response completeness/pagination, dependency scopes, advisory aliases and affected ranges. Store sanitized temporary evidence outside tracked files. Do not assume that the previous ten advisory matches remain unchanged.

Record total resolved dependencies, matched packages, distinct advisory IDs, severity distribution, compile/runtime/test scope, newly published or newly matched findings, patched versions, and public Maven Central availability. Distinguish advisory matches from confirmed application exposure. Document the audit date, sources, exact commands, exit codes, and limitations; do not claim a clean audit if data are incomplete.

## 5. Assess every residual advisory

Review each against current vendor documentation, OSV, GitHub Security Advisories, and actual source/configuration.

### Spring Boot
- GHSA-qrf8-rpgm-gx6r

### Spring Framework
- GHSA-96vf-qc2m-7q49
- GHSA-53cv-4frm-9p27
- GHSA-549f-4rpc-3rw9
- GHSA-cqhh-73qg-8434
- GHSA-j9f9-w8pj-32f8
- GHSA-pc63-qcmh-9cmg

### Spring Security
- GHSA-jvvm-h938-83p5
- GHSA-vj7f-9q44-g5xv

### JJWT
- GHSA-j78m-9g88-c867

Include any additional findings from the fresh audit.

For every advisory document:
1. Affected artifact and installed version.
2. Severity and aliases.
3. Vulnerable functionality.
4. Exploit prerequisites.
5. Whether that functionality is present in PulseOps AI.
6. Relevant source files, configuration properties and dependency paths.
7. Existing mitigations.
8. Available public and enterprise fixes.
9. Remaining exposure.
10. Recommended action.

Classify each as **Applicable**, **Not applicable under current configuration**, **Potentially applicable**, **Insufficient evidence**, or **No longer matched**. Do not classify a finding as not applicable solely based on absent keyword matches. Document the evidence and assumptions, and retain unresolved risk explicitly.

## 6. Application security review

Inspect the actual implementation of:
- Spring Security filter chains, HTTP authorization matchers (including trailing slash handling), Actuator exposure.
- First-admin setup protection, registration policy, JWT signing/verification, refresh rotation, role-based access control.
- Request DTO validation, collection/model binding, HTTP request size limits, authentication rate limiting.
- CORS and CSRF settings, error response handling.
- Servlet versus reactive dependencies, SSE, XSLT view processing, expression-language request matchers, JWE and JWT compression.

Distinguish controls actually implemented from those merely recommended in documentation. Identify security assumptions that become invalid during Phase 3 or Phase 4, especially future telemetry ingestion, log processing, external integration adapters, and streaming. Use safe, isolated verification only; do not alter persistent user data or test third-party systems.

## 7. Spring Boot maintenance strategy

PulseOps AI must remain a freely usable, forkable, open-source application starter. Evaluate:

### Option A — Retain Spring Boot 3.5 temporarily
- Current OSS support status, remaining public patches, residual advisory exposure.
- Required compensating controls, maintenance limitations, and conditions making this option unacceptable.

### Option B — Migrate to a supported Spring Boot 4.x release
Identify the appropriate currently supported stable public release, based on authoritative support and release information, not simply the newest version.

Assess compatibility with:
- Java 21 and Maven.
- Spring Framework 7 and Spring Security 7.
- Spring Data JPA and Hibernate.
- Jackson 3 migration, Servlet API and embedded Tomcat changes.
- Flyway and MySQL 8.4.
- Testcontainers and JJWT.
- Actuator and Micrometer.
- Docker images and existing deployment configuration.
- Planned Spring AI integration, Prometheus and Loki.

Inspect actual imports, APIs, configuration properties, and test infrastructure to identify changes. Estimate migration complexity, risks and effort; propose a staged migration plan with verification and rollback checkpoints. Do not execute the migration.

### Option C — Commercial Spring maintenance
Document availability, licensing and cost implications using vendor evidence. Treat this as a comparison option, not the preferred solution, because the application must be independently usable without paid dependencies.

Recommend the most sustainable public maintenance path. Verify current vendor support documentation and public artifact availability; distinguish research-backed facts from estimates. Do not mix incompatible Spring major versions or assert that a migration fixes everything without evidence.

## 8. JJWT maintenance assessment

Evaluate:
- Whether a patched public JJWT version is available.
- Whether the advisory affects the signed-token implementation.
- Whether encrypted or compressed token handling is reachable.
- Whether current request limits are sufficient.
- Whether Spring Security's JWT facilities are a suitable supported alternative.

Compare retaining JJWT with replacing it using Spring Security JWT facilities. Document security, compatibility (including existing token/session behavior), architectural implications and migration verification needs. Do not modify token implementation.

## 9. Verification

From backend with Java 21 and Docker available:

```powershell
mvn.cmd -B -ntp clean verify
```

Require at least 19 existing backend tests, zero failures/errors/skips, and actual successful MySQL 8.4 Testcontainers migration verification. Record any Flyway compatibility warning and limits of the migration evidence.

From frontend:

```powershell
npm.cmd ci
npm.cmd test
npm.cmd run lint
npm.cmd run build
npm.cmd audit
npm.cmd audit --omit=dev
```

Require at least 20 passing frontend tests; record both audit results and exact exit codes. Do not weaken tests or modify dependencies to obtain passing results. If any command fails, document its actual cause. If Docker or external audit services cannot be accessed, explicitly mark verification incomplete. Do not claim tests, audits, or browser checks were run unless observed.

## 10. Documentation deliverables

Create `docs/PHASE_2C_SECURITY_ASSESSMENT.md` containing:
- Executive summary.
- Fresh dependency audit and reproducible methodology.
- Complete advisory applicability matrix.
- Source-level evidence.
- Existing and missing security controls.
- Spring Boot support strategy comparison.
- JJWT maintenance assessment.
- Migration feasibility and estimated complexity.
- Recommended remediation sequence.
- Security risk register.
- Verification evidence.
- Outstanding decisions requiring user approval.

Append a concise Phase 2C section to `docs/PROGRESS_REPORT.md`, preserving all previous Phase 2A and Phase 2B sections.

**Only these two documentation files may be modified.** Do not edit the current work order or review register.

## 11. Final Git integrity verification

```powershell
git status --short --branch
git diff --stat
git diff --check
git diff --name-only
git diff --cached --name-only
```

Confirm no application source, dependency, database, Docker or frontend changes; no unexpected staged files or generated/audit artifacts; unchanged local and remote main references; unchanged and untracked `frontend/.npmrc` with matching SHA-256; and no commit/push performed. Also account for the new untracked assessment document in the final status.

## 12. Final response and stop condition

Return:
1. Executive summary.
2. Updated advisory counts.
3. Advisory applicability matrix.
4. Confirmed security controls and gaps.
5. Spring Boot maintenance comparison.
6. Recommended Spring Boot target, if applicable.
7. JJWT recommendation.
8. Test and audit verification results.
9. Modified files.
10. Remaining blockers.
11. Final Git status.
12. Proposed next implementation work order.

Mark the assessment **READY FOR REVIEW**, **BLOCKED**, or **VERIFICATION INCOMPLETE** based on actual evidence. READY FOR REVIEW requires a complete assessment and required verification, not necessarily zero residual advisory matches.

Do not declare Phase 2 security sign-off merely because tests pass. Do not implement remediation or begin Phase 3. Stop before committing or pushing; await explicit approval for publication and separately authorized remediation or framework migration.
