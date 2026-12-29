# PulseOps AI

Enterprise application monitoring, log exploration, and AI-assisted incident management platform.

## Architecture & Documentation

- [Technical Architecture](docs/ARCHITECTURE.md)
- [Database Schema](docs/DATABASE.md)
- [REST API Specification](docs/API.md)
- [Configuration & Docker Strategy](docs/CONFIGURATION.md)
- [Development, Testing & Security Plan](docs/DEVELOPMENT_PLAN.md)

## Quickstart (local development)

1. Copy `.env.example` to `.env` and replace the `DB_PASSWORD`, `DB_ROOT_PASSWORD`, and `JWT_SECRET` placeholders. The example uses the `dev,demo` profiles and disables the refresh-cookie `Secure` flag for local HTTP; use HTTPS and `PULSEOPS_COOKIE_SECURE=true` for production.
2. Start core containers (`mysql`, `backend`, `frontend`):
   ```bash
   docker compose up --build
   ```
3. Optionally enable the observability stack (`prometheus`, `loki`, `grafana`):
   ```bash
   docker compose --profile observability up --build
   ```

## Current implementation

Phase 1 infrastructure and the Phase 2 identity/frontend authentication implementation are present:

- First-administrator setup and login
- Rotating `HttpOnly` refresh cookies and in-memory access JWT handling
- Optional controlled self-registration
- Protected and ADMIN-role frontend routes
- Workspace settings and user provisioning/role/status management
- A responsive PulseOps AI application shell
- Serialized refresh-token rotation and last-active-administrator protection
- Production startup validation for database credentials and secure refresh cookies

Backend H2 tests and frontend tests/build/lint pass. A MySQL 8.4 Testcontainers migration test is included, but its execution requires an available Docker Engine. Demo observability dashboards, live incident/log/AI modules, external Prometheus/Loki/AI adapters, and CI/CD workflows remain future phases.
