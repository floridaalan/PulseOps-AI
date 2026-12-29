# PulseOps-AI — Repository Instructions for Coding Agents

## Source of truth
Read `docs/ARCHITECTURE.md`, `docs/DEVELOPMENT_PLAN.md`, `docs/CONFIGURATION.md`, and `docs/PHASE_2_VERIFICATION.md` before beginning a task. Read `docs/NEXT_TASK.md` for the current approved work order. Follow the scope and acceptance criteria there, and report results in `docs/PROGRESS_REPORT.md`.

## Product and architecture
- PulseOps-AI is an open-source, self-hostable modular monolith. Each fork/installation has its own MySQL database, users, credentials and workspace; never share deployment secrets or hosted state across installations.
- Backend: Java 21, Spring Boot, Spring Security, JPA, Flyway, MySQL 8.4 LTS, JWT and optional future Spring AI.
- Frontend: React, Vite, Tailwind, JavaScript/JSX (no TypeScript). Preserve the exported Stitch design system.
- Optional integrations: Prometheus, Loki, Grafana and AI provider. Demo mode must work without external services in later phases.
- Prefer Microsoft Azure for future cloud deployment plans, but do not introduce cloud dependencies without a work order.
- Preserve modular boundaries, existing APIs, authentication/RBAC, migrations and regression tests.

## Scope and safety
1. Work only on `development/phase-2-finalization` or another explicitly approved development branch; never commit to or merge into `main`.
2. **Do not execute the next task merely because it is present.** Wait for the user to tell you to execute `docs/NEXT_TASK.md`.
3. Before work: confirm branch, pull only when safe (do not discard local edits), inspect `git status`, read the current work order, and establish test baseline.
4. Make focused, reviewable changes and explain tradeoffs. Never use `git reset --hard`, `git clean -fd`, force pushes, blanket deletes or dependency `--force` upgrades.
5. Never commit secrets, `.env`, build output, `node_modules`, local caches, `frontend/.tsupgrader` or `frontend/.npmrc` unless the user explicitly changes the policy. Do not log tokens or credentials.
6. Maintain an immutable reference to checkpoint `2fd33383bf68b20757a4958c3197b257c97b408b`. No rewriting history.
7. For security upgrades: use official release notes and advisory sources; consider runtime vs test scope, exploitation preconditions, fixed versions, BOM alignment, Java 21, Node compatibility, Flyway/MySQL compatibility and Docker/Testcontainers behavior. Count OSV matches as advisory matches, not confirmed exploitable findings.
8. Prefer compatible Spring Boot-managed dependencies and minimal direct version overrides. Never blanket-change major versions or run `npm audit fix --force`.
9. Verify with backend tests including MySQL Testcontainers when Docker is available, frontend tests, lint, build, production and full npm audits, and an appropriate backend dependency audit. Never claim passes unless commands actually ran.
10. Keep an actionable, evidence-backed report in `docs/PROGRESS_REPORT.md`: work performed, file changes, exact verification commands/results, residual findings, risks, and proposed follow-up. Redact credentials.
11. Do not commit or push source changes without explicit user authorization. Do not start Phase 3 until Phase 2 sign-off.
12. Explain changes to a learner: **what**, **why**, and **how to verify**; avoid unnecessary rewrites.

## Collaboration
ChatGPT publishes scoped work orders to `docs/NEXT_TASK.md` on the development branch. The user synchronizes that branch in VS Code and instructs Codex to execute the work order. Codex implements locally and records results in `docs/PROGRESS_REPORT.md`. After user-approved commits/pushes, ChatGPT reviews GitHub changes and writes `docs/REVIEW.md` and the next work order. This is a GitHub-mediated workflow, **not** a live direct chat-to-IDE connection. Never assume ChatGPT sees uncommitted local files.
