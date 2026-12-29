# PulseOps AI — Configuration & Infrastructure Strategy

## 1. Core Principles

1. **Zero Secrets in Source Control:** No database passwords, JWT signing keys, LLM API keys, or default admin credentials are committed in `application.yml`, `Dockerfile`, or `docker-compose.yml`. Every secret is injected via environment variables or Docker secrets, with a documented `.env.example` template for forks.
2. **Independent Per-Installation Config:** Each GitHub fork or deployment defines its own database, JWT secret, workspace identity, and integration flags.
3. **Graceful Optionality:** PulseOps AI runs out-of-the-box with only MySQL 8.4 LTS (`demo` mode) and selectively enables Prometheus, Loki, Grafana, or Spring AI without code changes.

---

## 2. Spring Boot Profiles

| Profile | Intended Use | Behavior |
| :--- | :--- | :--- |
| `dev` | Local IDE development | Verbose SQL/debug logging, permissive localhost CORS (`http://localhost:5173`), Demo Mode enabled by default unless overridden |
| `demo` | Evaluation / portfolio / quickstart | Activates `DemoDataSeeder` & simulated periodic metric/log activity; works with zero external integrations |
| `prod` | Self-hosted production | Strict CORS origins, `show-details=when_authorized`, Demo Mode disabled by default, requires explicit `JWT_SECRET` and non-placeholder `DB_PASSWORD`, and requires `PULSEOPS_COOKIE_SECURE=true` (fails fast otherwise) |
| `test` | JUnit / Testcontainers CI runs | In-memory H2 MySQL compatibility mode (Phase 1) / Testcontainers MySQL 8.4 (Phase 2+), deterministic JWT test secret, external integrations mocked/disabled |

---

## 3. Environment Variable Reference

### 3.1 Core Database & Server
| Variable | Required | Default (`dev`) | Description |
| :--- | :--- | :--- | :--- |
| `SPRING_PROFILES_ACTIVE` | No | `dev,demo` | Active Spring profiles (`prod` recommended in production) |
| `SERVER_PORT` | No | `8080` | Backend HTTP port |
| `DB_NAME` | No | `pulseops` | Dedicated MySQL database name |
| `DB_PORT` | No | `3306` | Host port mapped to container `3306` (set to e.g. `3307` if another MySQL container/service uses `3306`) |
| `DB_URL` | Yes (`prod`) | `jdbc:mysql://localhost:3306/pulseops?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` | MySQL Connector/J JDBC URL |
| `DB_USERNAME` | Yes (`prod`) | `pulseops` | MySQL application username |
| `DB_PASSWORD` | **Yes** | *(none in `prod`)* | MySQL application user password (must be injected at runtime) |
| `DB_ROOT_PASSWORD` | **Yes** (Docker) | *(none)* | MySQL container root password for dedicated Compose instance |

### 3.2 Authentication, JWT & Bootstrap
| Variable | Required | Default | Description |
| :--- | :--- | :--- | :--- |
| `JWT_SECRET` | **Yes (`prod`)** | *(generated/dev-only fallback in `dev`)* | Base64-encoded HMAC-SHA256 key (`>= 256` bits). App refuses to start in `prod` if unset or weak. |
| `JWT_ACCESS_TTL_SECONDS` | No | `900` (15m) | Short-lived access token lifetime |
| `JWT_REFRESH_TTL_SECONDS` | No | `604800` (7d) | Rotating refresh token lifetime |
| `PULSEOPS_REGISTRATION_ENABLED` | No | `false` | Controls whether `/api/v1/auth/register` is enabled |
| `PULSEOPS_COOKIE_SECURE` | No | `true` (`prod`), `false` (`dev` local template) | Sets `Secure` attribute on refresh cookie; production startup rejects `false` |
| `PULSEOPS_BOOTSTRAP_ADMIN_EMAIL` | No | *(unset)* | Optional headless first-admin bootstrap email (ignored once any user exists) |
| `PULSEOPS_BOOTSTRAP_ADMIN_PASSWORD` | No | *(unset)* | Optional headless first-admin password (never logged or persisted in plain text) |

### 3.3 Demo Mode & Retention
| Variable | Required | Default | Description |
| :--- | :--- | :--- | :--- |
| `PULSEOPS_DEMO_ENABLED` | No | `true` (`demo`), `false` (`prod`) | Enables `DemoDataSeeder` and `DemoTelemetryAdapter` / `DemoLogAdapter` |
| `PULSEOPS_RETENTION_DAYS` | No | `30` | Retention window for pruned `metric_points` and `log_entries` |

### 3.4 Optional External Integrations
| Variable | Required | Default | Description |
| :--- | :--- | :--- | :--- |
| `PROMETHEUS_ENABLED` | No | `false` | Enables `PrometheusTelemetryAdapter` |
| `PROMETHEUS_BASE_URL` | If enabled | `http://prometheus:9090` | Prometheus HTTP API base URL |
| `PROMETHEUS_TIMEOUT_MS` | No | `3000` | Connect/read timeout for PromQL queries |
| `LOKI_ENABLED` | No | `false` | Enables `LokiLogAdapter` |
| `LOKI_BASE_URL` | If enabled | `http://loki:3100` | Loki HTTP API base URL |
| `LOKI_TIMEOUT_MS` | No | `4000` | Connect/read timeout for LogQL queries |
| `AI_ENABLED` | No | `false` | Enables `SpringAiAnalyzerAdapter` (falls back to heuristic analyzer if `false`) |
| `AI_PROVIDER` | If enabled | `openai` | Spring AI provider (`openai`, `ollama`, or OpenAI-compatible endpoint) |
| `AI_BASE_URL` | No | *(provider default)* | Custom base URL (e.g., `http://ollama:11434` for local LLMs) |
| `AI_API_KEY` | If cloud LLM | *(unset)* | Secret API key for LLM provider (never committed) |
| `AI_MODEL` | If enabled | `gpt-4o-mini` | Model identifier for root-cause analysis |
| `AI_TIMEOUT_MS` | No | `15000` | Timeout before falling back to heuristic diagnostics |

### 3.5 CORS & Frontend Build Config
| Variable | Required | Default | Description |
| :--- | :--- | :--- | :--- |
| `CORS_ALLOWED_ORIGINS` | Yes (`prod`) | `http://localhost:5173` | Comma-separated allowed browser origins |
| `VITE_API_BASE_URL` | No | `/api/v1` | Frontend API base path (Vite dev proxy forwards `/api` to `http://localhost:8080`) |

---

## 4. Docker & Docker Compose Topology

PulseOps AI uses a **profiled Docker Compose** design so users can run the lightweight core stack or opt into the full observability stack:

### Core Services (Always Started)
1. **`mysql`**: Dedicated MySQL 8.4 LTS container (`mysql:8.4`, UTF8MB4, UTC timezone) with isolated named volume `pulseops_mysqldata` and healthcheck (`mysqladmin ping`). Never reuses existing MySQL containers from other projects.
2. **`backend`**: Multi-stage Maven + Eclipse Temurin Java 21 JRE Alpine image, non-root user, waiting on `mysql` healthy.
3. **`frontend`**: Multi-stage Node 22 build (Vite bundle) served by Nginx (port `80` / mapped host port `3000`), proxying `/api/` and `/actuator/health` to `backend:8080` so browser requests remain same-origin without CORS friction.

### Optional `observability` Profile (`docker compose --profile observability up`)
4. **`prometheus`**: Scrapes `backend:8080/actuator/prometheus` and configured target services.
5. **`loki`**: Log aggregation backend receiving logs from shippers/containers.
6. **`grafana`**: Pre-provisioned datasource definitions (Prometheus + Loki) for deep infrastructure dashboards linked externally if desired.

> **Startup Modes:**
> - **Quickstart Demo:** `cp .env.example .env` (set `DB_PASSWORD`, `DB_ROOT_PASSWORD`, and `JWT_SECRET`), run `docker compose up -d` -> opens `/setup` with Demo Mode active.
> - The `.env.example` profile is for local HTTP development and sets `PULSEOPS_COOKIE_SECURE=false`. For HTTPS production deployments, use the `prod` profile and set it to `true`; Compose defaults this value to `true` when it is not explicitly provided.
> - **Full Stack:** Enable `PROMETHEUS_ENABLED=true`, `LOKI_ENABLED=true`, optionally `AI_ENABLED=true`, and start with `--profile observability`.

---

## 5. GitHub Fork Reusability Guidelines

1. Include `.env.example` documenting every variable with safe placeholder comments (`CHANGE_ME_GENERATE_32_BYTE_SECRET`), never real keys.
2. Include `.gitignore` entries for `.env`, `.env.local`, `*.pem`, `*.key`, `target/`, and `dist/`.
3. Keep `DemoDataSeeder` decoupled from Flyway SQL migrations so forks deploying to production do not inherit fake `INC-4821` incidents.
4. Keep SAML / GitHub OAuth disabled by default; forks wishing to add SSO can implement a `spring-boot-starter-oauth2-client` module behind an explicit `PULSEOPS_OAUTH_ENABLED` flag without modifying core screens.
