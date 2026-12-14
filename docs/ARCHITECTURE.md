# PulseOps AI — Technical Architecture

## 1. Executive Summary & Architectural Style

PulseOps AI is an enterprise application monitoring, log exploration, and AI-assisted incident management platform designed as a **Modular Monolith** with a single-page React frontend (**JavaScript**, Vite, Tailwind CSS, React Router, TanStack Query) backed by a Spring Boot REST API (Java, Spring Security, JWT, Spring Data JPA, MySQL 8.4 LTS, Spring AI).

Each deployment operates as **one independent workspace per installation**—owning its own MySQL database, user accounts, JWT/integration secrets, and monitoring configuration. This single-tenant-per-installation model eliminates cross-tenant complexity, keeps infrastructure lightweight for self-hosting and GitHub forks, and runs seamlessly in **Demo Mode** without external dependencies.

---

## 2. Confirmed Technology Stack

| Layer | Technology | Purpose |
| :--- | :--- | :--- |
| **Frontend Core** | React + Vite (**JavaScript**, `.jsx`/`.js`) | Fast SPA bundling; zero TypeScript overhead as confirmed |
| **Routing & State** | React Router + TanStack Query | Client-side routing, deep-linked URL state, server cache & `5s` polling |
| **Styling & Design** | Tailwind CSS + Stitch Design System | Exact preservation of tokens in [pulseops_ai_design_system.md](../design/stitch-export/pulseops_ai_design_system.md) |
| **Backend Core** | Java 21 + Spring Boot 3.x | Modular monolith REST API |
| **Security** | Spring Security + JWT (Access + Refresh) | Stateless API auth, RBAC, one-time admin bootstrap |
| **Persistence** | MySQL 8.4 LTS + Spring Data JPA + Flyway | Relational persistence and versioned schema migrations (`flyway-mysql`) |
| **AI Diagnostics** | Spring AI (Optional) | Optional LLM root-cause analysis with deterministic heuristic fallback |
| **Observability** | Prometheus + Loki + Grafana (Optional) | Optional live metrics & log backends; Grafana for deep infra dashboards |
| **Delivery & CI** | Docker, Docker Compose, GitHub Actions | Reproducible local/self-hosted stacks and automated CI pipelines |

---

## 3. High-Level System Architecture

```mermaid
flowchart TB
    User["SRE / Engineer Browser"] -->|"HTTPS / Static SPA"| Frontend["React SPA (JavaScript + Vite)"]
    Frontend -->|"REST JSON + Bearer JWT (/api/v1)"| Security["Spring Security + JWT Filter"]

    subgraph Backend["Spring Boot Modular Monolith"]
        Security --> Identity["identity module (Setup, Auth, Users)"]
        Security --> Workspace["workspace module (Installation Settings)"]
        Security --> Telemetry["telemetry module (KPIs & Services)"]
        Security --> Logs["logs module (Stream & Inspector)"]
        Security --> Incidents["incidents module (Queue & Timeline)"]
        Security --> AI["ai module (Root Cause & Steps)"]
        Demo["demo module (Seeder & Simulator)"] -.->|"Active when demo enabled"| Telemetry
        Demo -.-> Logs
        Demo -.-> Incidents
        Demo -.-> AI
    end

    Identity --> DB[("MySQL 8.4 LTS (Independent per install)")]
    Workspace --> DB
    Incidents --> DB
    AI --> DB
    Telemetry -->|"Demo / Cached"| DB
    Logs -->|"Demo / Local"| DB

    Telemetry -.->|"Optional PromQL"| Prom["Prometheus"]
    Logs -.->|"Optional LogQL"| Loki["Loki"]
    AI -.->|"Optional LLM via Spring AI"| LLM["External / Local LLM"]
    Prom -.-> Grafana["Grafana (Optional Ops Dashboards)"]
    Loki -.-> Grafana
```

---

## 4. Independent Workspace & First-Admin Bootstrap Model

### 4.1 One Workspace Per Installation
- Every PulseOps AI installation owns a dedicated MySQL 8.4 LTS database, JWT signing key, user directory, and optional integration configuration.
- There is no multi-tenant control plane or tenant-switching middleware; workspace identity (`name`, `environmentLabel`, `regionLabel`) is stored in a singleton `workspace_settings` record.
- Forks on GitHub can clone the repository, supply environment variables (`.env`), and launch an isolated instance via Docker Compose.

### 4.2 One-Time First-Administrator Setup
- On a fresh database (`users` table empty and `workspace_settings.setup_completed = false`), the system enters **Bootstrap Mode**.
- `GET /api/v1/system/status` reports `setupRequired: true`.
- The frontend redirects unauthenticated visitors to `/setup` (an initialization view styled with the Stitch auth card layout) to create the **first `ADMIN` account** and configure initial workspace identity (`workspaceName`, `environmentLabel`, `regionLabel`).
- Once `POST /api/v1/setup/admin` succeeds:
  1. The first user is persisted with role `ADMIN` and BCrypt-hashed password.
  2. `workspace_settings.setup_completed` is atomically set to `true`.
  3. All `/api/v1/setup/**` endpoints are **permanently locked** (`409 Conflict` / `403 Forbidden`), enforced both by database state and transactional locking (`SELECT ... FOR UPDATE` / unique singleton constraint).
- Alternatively, for headless CI/Docker deployments, optional bootstrap environment variables (`PULSEOPS_BOOTSTRAP_ADMIN_EMAIL`, `PULSEOPS_BOOTSTRAP_ADMIN_PASSWORD`) may initialize the first admin at startup if no users exist, after which those variables are ignored.

### 4.3 Controlled Registration Policy
- Public self-registration is **disabled by default** (`pulseops.auth.registration-enabled=false`).
- After first-admin setup, new users are provisioned by an `ADMIN` via `POST /api/v1/users`.
- An installation owner may explicitly enable self-registration via environment configuration (`PULSEOPS_REGISTRATION_ENABLED=true`) if desired, in which case registered users default to the lowest-privilege `VIEWER` role (never `ADMIN`).

---

## 5. Modular Monolith Boundaries (Backend)

All backend code lives in one Spring Boot application (`com.pulseops`), partitioned into cohesive package modules with strict dependency rules:

| Module (`com.pulseops.*`) | Responsibilities | Allowed Dependencies |
| :--- | :--- | :--- |
| `shared` | `ProblemDetail` error handler, pagination wrappers, UTC clock, JSON utils, audit base entities | None (framework only) |
| `identity` | First-admin setup, JWT service, Spring Security config, `User`, `RefreshToken`, RBAC | `shared`, `workspace` (setup flag) |
| `workspace` | Installation metadata (`workspace_settings`), integration capability reporting | `shared` |
| `telemetry` | Service health summaries, KPI aggregates, time-series points, `TelemetryProvider` SPI | `shared` |
| `logs` | Log stream search, filtering, trace correlation, payload inspection, `LogQueryProvider` SPI | `shared` |
| `incidents` | Incident lifecycle (`OPEN` -> `INVESTIGATING` -> `RESOLVED`), assignment, timeline events | `shared`, `identity` (assignee ref), `telemetry` (service ref) |
| `ai` | AI root-cause analysis, confidence scoring, remediation cards, investigation checklist, `AiAnalyzerProvider` SPI | `shared`, `incidents`, `logs`, `telemetry` |
| `demo` | Idempotent `DemoDataSeeder` & simulated telemetry/log generator (conditional bean) | `workspace`, `telemetry`, `logs`, `incidents`, `ai` |

**Boundary rules:**
- Modules communicate through Spring-managed service interfaces and DTOs, not cross-module repository calls.
- Optional integrations (`PrometheusTelemetryAdapter`, `LokiLogAdapter`, `SpringAiAnalyzerAdapter`) implement module SPI interfaces and are activated conditionally via `@ConditionalOnProperty`, ensuring zero runtime failures when disabled.

---

## 6. Frontend Architecture (JavaScript + React)

The frontend is organized in `frontend/src/` using standard JavaScript (`.js` / `.jsx`):

- **`src/app/`**: `App.jsx`, `router.jsx`, `queryClient.js`, `AuthContext.jsx`, `WorkspaceContext.jsx`
- **`src/api/`**: `apiClient.js` (Fetch/Axios wrapper with Bearer JWT + automatic refresh/401 handling), plus domain clients (`systemApi.js`, `authApi.js`, `overviewApi.js`, `incidentsApi.js`, `logsApi.js`, `aiApi.js`)
- **`src/components/layout/`**: `AppShell.jsx`, `Sidebar.jsx`, `TopHeader.jsx`, `AuthLayout.jsx`, `ProtectedRoute.jsx`
- **`src/components/ui/`**: Reusable Stitch primitives (`Button.jsx`, `InputField.jsx`, `Badge.jsx`, `Card.jsx`, `DataTable.jsx`, `StatusPill.jsx`)
- **`src/features/`**: Domain views and widgets (`overview/`, `incidents/`, `logs/`, `aiAnalysis/`, `auth/`, `setup/`)
- **`src/utils/`**: Date/UTC formatters (`4m ago`, `12:04:18.412 UTC`), metric formatters (`99.982%`, `128 ms`), clipboard helper, severity/status badge mappers

### Frontend Routes
| Route | Access | Screen Source |
| :--- | :--- | :--- |
| `/setup` | Public (only when `setupRequired === true`) | Adapted from `authentication/code.html` card shell |
| `/login` | Public (redirects to `/overview` if authenticated) | `authentication/code.html` |
| `/overview` (and `/`) | Authenticated (`VIEWER+`) | `overview_dashboard/code.html` |
| `/incidents` | Authenticated (`VIEWER+`) | `incident_management/code.html` |
| `/logs` | Authenticated (`VIEWER+`) | `log_explorer/code.html` |
| `/ai-analysis` & `/ai-analysis/:incidentKey` | Authenticated (`VIEWER+`) | `ai_incident_analysis/code.html` |
| `/settings` | Authenticated (`ADMIN`) | Lightweight admin workspace & user management panel (using Stitch card/table/input primitives) |

---

## 7. Stitch Export Alignment: Visual Placeholders vs. Real Functionality

The Stitch HTML files contain static visual elements that must be distinguished from real v1 system behavior:

| Stitch Element | Location | Export Behavior (Placeholder) | Actual v1 Implementation |
| :--- | :--- | :--- | :--- |
| `SAML SSO` & `GitHub` buttons | `authentication/code.html` | Direct `<a>` links to Overview | **Hidden/Omitted by default.** Only rendered if explicit OAuth2/SAML providers are configured in a future phase. |
| `Create account` tab | `authentication/code.html` | Always visible | **Conditionally rendered** only when `systemStatus.registrationEnabled === true` (false by default). |
| `Forgot password?` link | `authentication/code.html` | Anchor `#reset` | Hidden or triggers admin-contact notice in v1 unless SMTP reset flow is configured. |
| `prod · us-east-1` & `Production` | Sidebar & Header | Hardcoded strings | Driven by `workspace_settings` (`regionLabel`, `environmentLabel`) + interactive environment selector when multiple environments exist. |
| `Elena Vance` / `EV` / `Staff SRE` | Sidebar footer | Hardcoded profile | Populated from authenticated `GET /api/v1/auth/me` user profile and role. |
| `Live · 5s` indicator | Top Header | Static green dot | Bound to TanStack Query `refetchInterval: 5000` with user toggle to pause/resume live polling. |
| `Last 24h` chip | Top Header | Static `<div>` | Interactive timeframe selector synchronized with dashboard queries. |
| Incident badge `4` | Sidebar nav | Hardcoded `4` | Live count of non-resolved (`OPEN` + `INVESTIGATING`) incidents from API. |
| SVG `chartPresets` | `overview_dashboard/code.html` | Static SVG `d` strings & fixed X-axis | Data-driven SVG/chart component rendering dynamic timestamps, tooltips, and anomaly markers from `/api/v1/dashboard/overview`. |
| `Resolve incident`, `Acknowledge & assign`, `Re-run analysis` | Incidents & AI Analysis | Non-functional buttons | Real `PATCH`/`POST` mutations with optimistic/invalidated TanStack Query state and RBAC (`ENGINEER` / `ADMIN` only). |
| `Copy command` | `ai_incident_analysis/code.html` | Changes text on 1st card only | Shared `navigator.clipboard.writeText` helper with transient `Copied` state across all remediation cards. |

---

## 8. Integration & Operating Modes

PulseOps AI supports three runtime combinations cleanly through SPI adapters:

1. **Demo Mode (`PULSEOPS_DEMO_ENABLED=true`, default for quickstart):**
   - Seeds realistic services (`api-gateway`, `checkout-api`, `billing-worker`, `auth-service`, `search-index`, `notification-svc`), sample time-series metrics, logs, incident `INC-4821`, and heuristic AI analysis reports into MySQL.
   - No Prometheus, Loki, or LLM API key required.
2. **External Observability Mode (`PROMETHEUS_ENABLED=true` and/or `LOKI_ENABLED=true`):**
   - `TelemetryProvider` queries Prometheus HTTP API (`/api/v1/query_range`) for live service/request metrics.
   - `LogQueryProvider` queries Loki HTTP API (`/loki/api/v1/query_range`) for live log streams and trace inspection.
   - Incident storage, timelines, and user state always remain in MySQL.
3. **AI-Enabled Mode (`AI_ENABLED=true`):**
   - `SpringAiAnalyzerAdapter` invokes the configured Spring AI `ChatClient` (OpenAI-compatible, Ollama, etc.) using structured incident context + correlated error logs + metric anomalies, returning structured JSON mapped to `AiAnalysisReport`.
   - When `AI_ENABLED=false` (or provider unreachable), `FallbackHeuristicAnalyzerAdapter` produces deterministic rule-based summaries or returns demo diagnostics gracefully without breaking incident workflows.

---

## 9. Architectural Risks & Mitigations

| Risk | Impact | Mitigation |
| :--- | :--- | :--- |
| **First-admin race condition** | Two concurrent requests could attempt to create initial admin | Enforce single-admin creation inside a DB transaction checking `setup_completed = false` + singleton `workspace_settings` lock. |
| **External Prometheus/Loki/LLM latency or downtime** | Dashboard or AI page hangs | Strict HTTP connect/read timeouts (`2s–5s` for telemetry/logs, `15s` for AI), circuit-breaking/graceful degradation, and explicit UI degraded banners. |
| **Prompt injection via raw log payloads** | Malicious log strings manipulating Spring AI output | Delimit log evidence as untrusted data in system prompt, enforce structured JSON schema output, and never auto-execute AI-suggested commands (copy-only). |
| **Secrets committed in GitHub forks** | Credential leakage | Store zero secrets in `application.yml` or Compose files; ship `.env.example` with placeholders and `.gitignore` rules for `.env`. |
| **Static Stitch drift during UI build** | Inconsistent styling or broken dark contrast | Centralize Stitch tokens in `tailwind.config.js` and audit UI components against [pulseops_ai_design_system.md](../design/stitch-export/pulseops_ai_design_system.md). |
