# PulseOps AI

Enterprise application monitoring, log exploration, and AI-assisted incident management platform.

## Architecture & Documentation

- [Technical Architecture](docs/ARCHITECTURE.md)
- [Database Schema](docs/DATABASE.md)
- [REST API Specification](docs/API.md)
- [Configuration & Docker Strategy](docs/CONFIGURATION.md)
- [Development, Testing & Security Plan](docs/DEVELOPMENT_PLAN.md)

## Quickstart (Phase 1 Foundation)

1. Copy `.env.example` to `.env` and fill in your local `DB_PASSWORD`, `DB_ROOT_PASSWORD`, and `JWT_SECRET`.
2. Start core containers (`mysql`, `backend`, `frontend`):
   ```bash
   docker compose up --build
   ```
3. Optionally enable the observability stack (`prometheus`, `loki`, `grafana`):
   ```bash
   docker compose --profile observability up --build
   ```

## Current implementation

Phase 1 infrastructure and the Phase 2 identity/frontend authentication flow are implemented:

- First-administrator setup and login
- Rotating `HttpOnly` refresh cookies and in-memory access JWT handling
- Optional controlled self-registration
- Protected and ADMIN-role frontend routes
- Workspace settings and user provisioning/role/status management
- A responsive PulseOps AI application shell

Demo observability dashboards, live incident/log/AI modules, external Prometheus/Loki/AI adapters, and CI/CD workflows remain future phases.
