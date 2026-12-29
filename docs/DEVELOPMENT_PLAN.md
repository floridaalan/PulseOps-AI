# PulseOps AI — Development, Testing & Security Plan

## 1. Phased Delivery Roadmap

### Phase 1: Repository Foundation & Infrastructure Skeleton
- Add root `.gitignore`, `.env.example`, `docker-compose.yml` (core + `observability` profile), and Prometheus/Loki/Grafana starter configs.
- Scaffold `backend/` (Maven + Spring Boot 3.x + Java 21 + Flyway + MySQL 8.4 LTS) with modular package layout (`shared`, `identity`, `workspace`, `telemetry`, `logs`, `incidents`, `ai`, `demo`).
- Scaffold `frontend/` (Vite + React + **JavaScript** + Tailwind CSS + `@tailwindcss/forms` + React Router + TanStack Query).
- Port the exact Stitch Tailwind tokens, Google Fonts (`Wix Madefor Display`, `Instrument Sans`, `Spline Sans Mono`), and `Material Symbols Outlined` from [pulseops_ai_design_system.md](../design/stitch-export/pulseops_ai_design_system.md).

### Phase 2: Database, Identity & One-Time First-Admin Setup
- Author the `V1` Flyway migration for identity and workspace tables. Migrations `V2`–`V4` in `DATABASE.md` cover later observability and incident domains and are not Phase 2 deliverables.
- Implement `identity` & `workspace` modules:
  - `GET /api/v1/system/status`
  - `POST /api/v1/setup/admin` (transactional one-time lock)
  - `POST /api/v1/auth/login`, `refresh`, `logout`, `GET /api/v1/auth/me`
  - Controlled `POST /api/v1/auth/register` (disabled by default)
  - Admin user & workspace management endpoints (`/api/v1/users`, `/api/v1/workspace`)
- Build frontend `AuthLayout`, `/setup` wizard, `/login` page (conditional registration tab, OAuth buttons hidden unless configured), and `ProtectedRoute` / JWT refresh interceptor.

**Phase 2 is functionally verified. Formal sign-off is pending security remediation.** See the [verification report](PHASE_2_VERIFICATION.md).
- V1 core identity/workspace schema is implemented and covered by integration tests.
- The backend provides first-admin setup, login, refresh/logout, current-session, registration policy, workspace, and user-management APIs.
- The frontend provides setup and login/register flows, in-memory access-token handling, refresh-cookie session restoration, protected/public/role routes, a persistent application shell, workspace settings, and user administration.
- Concurrent refresh rotation and last-active-administrator protection are serialized and covered by regression tests.
- Production startup rejects missing/placeholder database passwords and insecure refresh-cookie configuration.
- Frontend Vitest coverage includes API refresh behavior, authentication context, route guards, setup/login, workspace settings, and user provisioning.
- MySQL 8.4.13 Testcontainers verification passed: Flyway V1 applied and validated, and schema assertions passed. The Testcontainers dependencies are test-scoped at 2.0.5; this version was needed for Docker Engine API compatibility.
- Flyway emitted a compatibility warning because MySQL 8.4 is newer than its stated supported/tested MySQL version (8.1). V1 execution and schema validation succeeded on MySQL 8.4.13; this runtime result is not a claim of Flyway certification for MySQL 8.4.
- Maven packaging passed with 19 tests including the MySQL migration test. There were no failures, errors or skips.
- A clean frontend install, all 20 tests across six files, ESLint and the production build passed with Vitest 4.1.12 and Vite 6.4.6. Earlier Compose validation recorded Actuator health as UP. The checkpoint review did not repeat that smoke test.
- The production npm audit returned zero findings. The six previously recorded tooling findings were absent. The full audit reported two high-severity development dependency findings involving jsdom and parse5.
- OSV matched 83 distinct backend advisories across 21 of 126 resolved Maven dependencies. The previous revision had 82 across 20 of 111. The additional match affects test-scoped commons-lang3 3.17.0. Runtime dependencies also require review.
- Phase 2 implementation does not include Demo Mode, observability views, external integration adapters, or CI/CD workflows.

### Phase 3: Demo Mode & Core Observability Screens (MVP)
- Implement `DemoDataSeeder` (seeded services, 24h/7d metric points, correlated logs, incidents `INC-4821`..`INC-4810`, timelines, and heuristic AI analysis reports).
- Implement `telemetry`, `logs`, `incidents`, and `ai` modules with local/demo SPI adapters.
- Build shared `AppShell` (`Sidebar` + `TopHeader` + live `5s` polling toggle + timeframe/environment controls) and all 4 workspace views:
  1. **Overview Dashboard** (`/overview`) with dynamic data-driven SVG/chart component replacing hardcoded Stitch path strings.
  2. **Incident Management** (`/incidents`) with server-backed search/filtering/sorting, master-detail panel, timeline updates, and RBAC-gated triage actions.
  3. **Log Explorer** (`/logs`) with trace deep-linking (`?traceId=...`), level/service filtering, and JSON payload inspector.
  4. **AI Incident Analysis** (`/ai-analysis/:incidentKey`) with heuristic fallback diagnostics, copyable remediation commands, and persisted investigation checklist steps.

### Phase 4: Optional External Integrations (Prometheus, Loki, Spring AI)
- Implement `PrometheusTelemetryAdapter` (`@ConditionalOnProperty(name = "pulseops.integrations.prometheus.enabled", havingValue = "true")`) querying `/api/v1/query_range`.
- Implement `LokiLogAdapter` querying `/loki/api/v1/query_range`.
- Implement `SpringAiAnalyzerAdapter` using Spring AI `ChatClient` with strict structured JSON output and automatic fallback to `FallbackHeuristicAnalyzerAdapter` on timeout/error.
- Wire `/settings` admin view showing live integration connection statuses (read-only status indicators—never exposing secret keys to the UI).

### Phase 5: CI/CD, Container Hardening & Release Polish
- Add GitHub Actions workflows (`.github/workflows/ci.yml`) for backend tests, frontend lint/test/build, and Docker image build verification.
- Verify fresh-fork installation flow (`cp .env.example .env && docker compose up`) with empty DB -> `/setup` -> full Demo Mode walkthrough.

---

## 2. Stitch Design Preservation Checklist

- **Exact Theme Tokens:** `tailwind.config.js` preserves all 39 color tokens, 13 typography scale definitions, 7 spacing tokens, 6 radius tokens, and 3 transition curves/durations from `design/stitch-export/pulseops_ai_design_system.md`.
- **JavaScript Only:** All React components, hooks, API clients, and tests use `.js`/`.jsx` (zero `.ts`/`.tsx` files).
- **Visual Parity:**
  - Deep navy surface hierarchy (`#040E1F` -> `#081425` -> `#111C2D` -> `#152031` -> `#1F2A3C`) with `1px` `outline-variant` (`#424754`) borders—no drop shadows or blur overlays.
  - `tabular-nums` on all KPI figures, latencies, percentages, badge counts, and UTC timestamps.
  - Semantic status hues (`success`, `warning`, `error`) reserved strictly for telemetry and severity indicators.
- **Placeholder Cleanup:** Static HTML placeholders (`SAML SSO`, `GitHub`, hardcoded `Elena Vance`, hardcoded `4` badge, hardcoded SVG strings) are replaced cleanly with API-driven state or hidden when unconfigured.

---

## 3. Testing Strategy

### 3.1 Backend Testing (Java / Spring Boot)
| Layer | Tools | Scope |
| :--- | :--- | :--- |
| **Unit Tests** | JUnit 5 + Mockito | JWT token lifecycle, RBAC rules, incident state transitions, heuristic AI scoring, metric/log query builders |
| **Repository & Migration Tests** | Spring Data JPA + H2 for routine integration tests; Testcontainers (MySQL 8.4 LTS) for database-specific validation | V1 identity/workspace migration and singleton constraint; later migrations are validated with their respective phases |
| **API & Security Integration Tests** | `MockMvc` + H2 (MySQL mode); MySQL-specific migration coverage via Testcontainers when Docker is available | One-time `/setup/admin` lock (`409` on second attempt), registration disabled (`403`), JWT refresh rotation & logout revocation, concurrent refresh/admin safety, and RBAC enforcement |
| **Optional Adapter Tests** | WireMock / MockWebServer | Prometheus PromQL response mapping, Loki LogQL mapping, Spring AI timeout -> heuristic fallback |

### 3.2 Frontend Testing (JavaScript / React)
| Layer | Tools | Scope |
| :--- | :--- | :--- |
| **Unit & Component Tests** | Vitest + React Testing Library | `Badge`, `Card`, `DataTable`, formatters (`99.982%`, `4m ago`), copy-to-clipboard behavior, RBAC button visibility |
| **Integration / Hook Tests** | Vitest + MSW (Mock Service Worker) | `/setup` redirect when `setupRequired=true`, login/refresh flow, incident filtering & resolution mutation, log explorer trace deep-linking |
| **Build & Lint Gate** | ESLint + `vite build` | Catch unused imports, hook rule violations, and Tailwind bundle issues |

### 3.3 End-to-End Smoke Verification
- Automated CI smoke step (or script) booting `docker compose` in Demo Mode, waiting for `/actuator/health`, completing `POST /api/v1/setup/admin`, logging in, and querying `/api/v1/dashboard/overview`, `/api/v1/incidents`, `/api/v1/logs`, and `/api/v1/incidents/INC-4821/ai-analysis`.

---

## 4. Security Considerations Checklist

1. **Authentication & Token Hygiene:**
   - Passwords hashed with BCrypt (cost `>= 12`); password validation enforces minimum `12` characters.
   - Short-lived access JWT (`15m`) kept in memory (never `localStorage` if avoidable, or paired with strict CSP/XSS hygiene) + rotating `HttpOnly`, `SameSite=Lax` refresh cookie whose SHA-256 hash is stored in `refresh_tokens`.
2. **Bootstrap & Authorization Safety:**
   - `/api/v1/setup/**` locked permanently after first `ADMIN` creation.
   - Public registration disabled by default (`PULSEOPS_REGISTRATION_ENABLED=false`); when enabled, strictly assigns `VIEWER`.
   - Method-level `@PreAuthorize` checks across all mutation endpoints (`ENGINEER` / `ADMIN`).
3. **Secret & Input Protection:**
   - Startup validator fails fast in `prod` if `JWT_SECRET` or `DB_PASSWORD` is missing/placeholder, or if the refresh cookie is not `Secure`.
   - Bean Validation (`@Valid`) on all request DTOs; parameterized JPA/Criteria queries only (no raw string SQL concatenation).
   - Log ingestion strips sensitive headers/keys (`Authorization`, `Cookie`, `password`, `token`); React renders log messages and AI text via safe JSX text escaping (never `dangerouslySetInnerHTML`).
   - AI remediation commands are strictly **display + copy-only**—the backend never executes shell/kubectl/SQL commands suggested by an LLM.
4. **Network & Container Hardening:**
   - Backend image runs as a non-root user; frontend container hardening remains in Phase 5. Nginx serves the static bundle and proxies `/api` internally.
   - Production deployments must explicitly set `CORS_ALLOWED_ORIGINS` to trusted origins; the application default remains `http://localhost:5173` and the startup validator does not require an override. Actuator endpoints are restricted except `/actuator/health` liveness/readiness.

---

## 5. Risk Register

| Risk | Likelihood | Severity | Mitigation |
| :--- | :---: | :---: | :--- |
| **Misconfigured production instance starting in Demo Mode** | Medium | High | `prod` profile sets `PULSEOPS_DEMO_ENABLED=false` explicitly and logs an unmistakable warning banner if Demo Mode is active. |
| **External Prometheus/Loki query spikes slowing UI** | Medium | Medium | Enforce `3s–4s` HTTP timeouts, bounded `range` & `size` query caps, and return partial/degraded status rather than blocking page load. |
| **Spring AI cost or latency surprises** | Medium | Medium | Trigger AI analysis only on demand (`GET` cached report or explicit `Re-run analysis`), enforce `15s` timeout + token limits, and support local Ollama models. |
| **XSS via malicious application log payloads** | Low | High | Render all log messages, stack traces, and AI output as escaped React text nodes; configure strict CSP headers in Nginx. |
| **Fork deployments leaking default secrets** | Medium | High | Zero default secrets in `prod` profile; `.env` excluded in `.gitignore`; `.env.example` contains placeholders only. |
