# PulseOps AI — Database Architecture & Schema

## 1. Overview

PulseOps AI uses **MySQL 8.4 LTS** (InnoDB engine, `utf8mb4` / `utf8mb4_unicode_ci`) as its sole relational data store, accessed via **Spring Data JPA (Hibernate)** with **MySQL Connector/J** and schema evolution managed by **Flyway** (`flyway-core` + `flyway-mysql`, `classpath:db/migration`).

Each installation provisions its own dedicated MySQL container and independent database—no multi-tenant discriminator columns are required, and existing MySQL containers from other projects are never shared.

### Core Conventions
- **Primary Keys:** `CHAR(36)` storing standard UUID strings (generated in Java via `UUID.randomUUID()` / UUIDv7) for straightforward SQL inspection in MySQL CLI and Workbench.
- **Timestamps:** All timestamps use `DATETIME(6)` stored in UTC (`--default-time-zone=+00:00`, `serverTimezone=UTC`, `hibernate.jdbc.time_zone=UTC`), serialized as ISO-8601 UTC strings (`Instant`).
- **Booleans:** `TINYINT(1)` / `BOOLEAN`.
- **JSON Columns:** Native MySQL `JSON` data type for structured payloads and metadata.
- **Enum Persistence:** Stored as `VARCHAR` with MySQL 8.4 `CHECK` constraints for safe schema evolution.
- **Migration Safety:** `spring.jpa.hibernate.ddl-auto=validate` in production and dev; Flyway owns all DDL.

---

## 2. Entity Relationship Diagram

```mermaid
erDiagram
    WORKSPACE_SETTINGS {
        char36 id PK
        varchar name
        varchar environment_label
        varchar region_label
        boolean setup_completed
        datetime6 setup_completed_at
        boolean registration_enabled
        datetime6 updated_at
    }

    USERS {
        char36 id PK
        varchar email UK
        varchar full_name
        varchar password_hash
        varchar role
        varchar status
        varchar avatar_initials
        datetime6 last_login_at
        datetime6 created_at
        datetime6 updated_at
    }

    REFRESH_TOKENS {
        char36 id PK
        char36 user_id FK
        varchar token_hash UK
        datetime6 expires_at
        datetime6 revoked_at
        datetime6 created_at
    }

    MONITORED_SERVICES {
        char36 id PK
        varchar slug UK
        varchar display_name
        varchar environment
        varchar region
        varchar status
        decimal uptime_pct
        int p95_latency_ms
        decimal error_rate_pct
        datetime6 last_checked_at
        datetime6 created_at
    }

    METRIC_POINTS {
        char36 id PK
        char36 service_id FK
        varchar environment
        datetime6 bucket_time
        int requests_2xx
        int errors_5xx
        int avg_latency_ms
        int p95_latency_ms
        boolean is_anomaly
        varchar source
    }

    LOG_ENTRIES {
        char36 id PK
        datetime6 timestamp_utc
        varchar level
        varchar service_slug
        varchar environment
        varchar trace_id
        varchar pod_name
        varchar http_status
        text message
        json payload_json
        varchar source
        datetime6 created_at
    }

    INCIDENTS {
        char36 id PK
        varchar incident_key UK
        varchar title
        char36 service_id FK
        varchar environment
        varchar severity
        varchar status
        varchar impact_summary
        char36 assignee_id FK
        datetime6 detected_at
        datetime6 acknowledged_at
        datetime6 resolved_at
        datetime6 created_at
        datetime6 updated_at
    }

    INCIDENT_TIMELINE_EVENTS {
        char36 id PK
        char36 incident_id FK
        datetime6 event_time_utc
        varchar event_type
        char36 actor_user_id FK
        varchar actor_label
        text summary
        json metadata_json
        datetime6 created_at
    }

    AI_ANALYSIS_REPORTS {
        char36 id PK
        char36 incident_id FK
        varchar provider_type
        varchar model_name
        text summary
        text possible_root_cause
        int confidence_score
        varchar confidence_tier
        int log_correlation_pct
        int metric_alignment_pct
        int deploy_correlation_pct
        json correlated_log_ids_json
        char36 generated_by_user_id FK
        datetime6 generated_at
    }

    AI_RECOMMENDATIONS {
        char36 id PK
        char36 report_id FK
        int sort_order
        varchar title
        varchar urgency
        text rationale
        text command_text
    }

    AI_INVESTIGATION_STEPS {
        char36 id PK
        char36 report_id FK
        int sort_order
        varchar title
        text description
        boolean completed
        char36 completed_by_user_id FK
        datetime6 completed_at
    }

    USERS ||--o{ REFRESH_TOKENS : "holds"
    USERS ||--o{ INCIDENTS : "assigned to"
    USERS ||--o{ INCIDENT_TIMELINE_EVENTS : "triggers"
    USERS ||--o{ AI_ANALYSIS_REPORTS : "requests"
    USERS ||--o{ AI_INVESTIGATION_STEPS : "completes"
    MONITORED_SERVICES ||--o{ METRIC_POINTS : "emits"
    MONITORED_SERVICES ||--o{ INCIDENTS : "experiences"
    INCIDENTS ||--o{ INCIDENT_TIMELINE_EVENTS : "records"
    INCIDENTS ||--o{ AI_ANALYSIS_REPORTS : "analyzed by"
    AI_ANALYSIS_REPORTS ||--o{ AI_RECOMMENDATIONS : "suggests"
    AI_ANALYSIS_REPORTS ||--o{ AI_INVESTIGATION_STEPS : "defines"
```

---

## 3. Table Specifications & Constraints

### 3.1 `workspace_settings` (Singleton Table)
Stores the single independent workspace configuration for this installation.
- **Singleton enforcement:** `singleton_lock TINYINT(1) NOT NULL DEFAULT 1`, `CONSTRAINT chk_workspace_singleton CHECK (singleton_lock = 1)`, and `UNIQUE KEY uk_workspace_singleton (singleton_lock)`.
- **Key columns:** `name` (`VARCHAR(120)`), `environment_label` (`VARCHAR(60)`, e.g. `Production`), `region_label` (`VARCHAR(60)`, e.g. `prod · us-east-1`), `setup_completed` (`TINYINT(1) NOT NULL DEFAULT 0`), `setup_completed_at` (`DATETIME(6)`), `registration_enabled` (`TINYINT(1) NOT NULL DEFAULT 0`).

### 3.2 `users`
- `email` (`VARCHAR(255) NOT NULL UNIQUE`) — normalized lowercase before persistence.
- `full_name` (`VARCHAR(120) NOT NULL`), `avatar_initials` (`VARCHAR(4) NOT NULL`).
- `password_hash` (`VARCHAR(255) NOT NULL`) — BCrypt (cost >= 12).
- `role` (`VARCHAR(20) NOT NULL`, `CHECK (role IN ('ADMIN', 'ENGINEER', 'VIEWER'))`).
- `status` (`VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'`, `CHECK (status IN ('ACTIVE', 'DISABLED'))`).
- `last_login_at` (`DATETIME(6)`).

### 3.3 `refresh_tokens`
Supports short-lived JWT access tokens + revocable rotating refresh tokens.
- `user_id` (`CHAR(36) NOT NULL`, FK to `users(id)` `ON DELETE CASCADE`).
- `token_hash` (`VARCHAR(128) NOT NULL UNIQUE`) — SHA-256 hash of opaque refresh token (raw token is never stored).
- `expires_at` (`DATETIME(6) NOT NULL`), `revoked_at` (`DATETIME(6) NULL`).
- **Index:** `idx_refresh_tokens_user_id` on `(user_id)`.

### 3.4 `monitored_services`
Represents services visible in the Overview Dashboard (`api-gateway`, `checkout-api`, etc.).
- `slug` (`VARCHAR(80) NOT NULL UNIQUE`), `display_name` (`VARCHAR(120) NOT NULL`).
- `environment` (`VARCHAR(40) NOT NULL DEFAULT 'Production'`), `region` (`VARCHAR(40) NOT NULL`).
- `status` (`VARCHAR(20) NOT NULL`, `CHECK (status IN ('HEALTHY', 'DEGRADED', 'CRITICAL'))`).
- `uptime_pct` (`DECIMAL(6,3) NOT NULL`), `p95_latency_ms` (`INT NOT NULL`), `error_rate_pct` (`DECIMAL(5,2) NOT NULL`).
- **Index:** `idx_services_env_status` on `(environment, status)`.

### 3.5 `metric_points`
Stores bucketed HTTP request/error/latency metrics for Demo Mode and local caching when Prometheus is disabled or unavailable.
- `service_id` (`CHAR(36) NULL`, FK to `monitored_services(id)` `ON DELETE CASCADE`) — `NULL` represents aggregate edge gateway/cluster totals.
- `environment` (`VARCHAR(40) NOT NULL`), `bucket_time` (`DATETIME(6) NOT NULL`).
- `requests_2xx` (`INT NOT NULL`), `errors_5xx` (`INT NOT NULL`), `avg_latency_ms` (`INT NOT NULL`), `p95_latency_ms` (`INT NOT NULL`).
- `is_anomaly` (`TINYINT(1) NOT NULL DEFAULT 0`), `source` (`VARCHAR(20) NOT NULL`, `CHECK (source IN ('DEMO', 'PROMETHEUS_CACHE', 'INGESTED'))`).
- **Index:** `idx_metric_points_env_time` on `(environment, bucket_time DESC)`.

### 3.6 `log_entries`
Stores structured logs in Demo Mode or local log ingestion; bypassed when `LokiLogAdapter` queries Loki directly.
- `timestamp_utc` (`DATETIME(6) NOT NULL`).
- `level` (`VARCHAR(10) NOT NULL`, `CHECK (level IN ('ERROR', 'WARN', 'INFO', 'DEBUG'))`).
- `service_slug` (`VARCHAR(80) NOT NULL`), `environment` (`VARCHAR(40) NOT NULL`).
- `trace_id` (`VARCHAR(64)`), `pod_name` (`VARCHAR(120)`), `http_status` (`VARCHAR(40)`).
- `message` (`TEXT NOT NULL`), `payload_json` (`JSON NOT NULL`).
- `source` (`VARCHAR(20) NOT NULL`, `CHECK (source IN ('DEMO', 'INGESTED'))`).
- **Indexes:**
  - `idx_logs_ts_desc` on `(timestamp_utc DESC)`
  - `idx_logs_filter` on `(environment, level, service_slug, timestamp_utc DESC)`
  - `idx_logs_trace_id` on `(trace_id)`
  - Optional InnoDB `FULLTEXT` index on `message` if keyword log search scales in standalone mode.

### 3.7 `incidents` & `incident_key_sequence`
- `incident_key` (`VARCHAR(20) NOT NULL UNIQUE`) — human-readable key e.g. `INC-4821` (generated atomically via an `incident_key_sequence` counter table using `AUTO_INCREMENT` or transactional row lock, since MySQL 8.4 does not provide standalone `CREATE SEQUENCE`).
- `title` (`VARCHAR(200) NOT NULL`).
- `service_id` (`CHAR(36) NOT NULL`, FK to `monitored_services(id)`).
- `environment` (`VARCHAR(40) NOT NULL`), `impact_summary` (`VARCHAR(200)`).
- `severity` (`VARCHAR(16) NOT NULL`, `CHECK (severity IN ('CRITICAL', 'HIGH', 'MEDIUM', 'LOW'))`).
- `status` (`VARCHAR(20) NOT NULL`, `CHECK (status IN ('OPEN', 'INVESTIGATING', 'RESOLVED'))`).
- `assignee_id` (`CHAR(36) NULL`, FK to `users(id)` `ON DELETE SET NULL`).
- `detected_at` (`DATETIME(6) NOT NULL`), `acknowledged_at` (`DATETIME(6)`), `resolved_at` (`DATETIME(6)`).
- **Indexes:** `idx_incidents_status_severity_detected` on `(status, severity, detected_at DESC)`.

### 3.8 `incident_timeline_events`
Append-only audit and triage timeline for each incident.
- `incident_id` (`CHAR(36) NOT NULL`, FK to `incidents(id)` `ON DELETE CASCADE`).
- `event_time_utc` (`DATETIME(6) NOT NULL`).
- `event_type` (`VARCHAR(32) NOT NULL`, `CHECK (event_type IN ('DETECTED', 'ALERT_TRIGGERED', 'ACKNOWLEDGED', 'ASSIGNED', 'AI_CORRELATED', 'NOTE', 'RESOLVED'))`).
- `actor_user_id` (`CHAR(36) NULL`, FK to `users(id)` `ON DELETE SET NULL`), `actor_label` (`VARCHAR(120) NOT NULL`).
- `summary` (`TEXT NOT NULL`), `metadata_json` (`JSON NOT NULL`).
- **Index:** `idx_timeline_incident_time` on `(incident_id, event_time_utc DESC)`.

### 3.9 `ai_analysis_reports`, `ai_recommendations`, `ai_investigation_steps`
Stores generated AI or heuristic root-cause analysis reports so results load immediately and support checklist tracking.
- `ai_analysis_reports`:
  - `incident_id` (`CHAR(36) NOT NULL`, FK to `incidents(id)` `ON DELETE CASCADE`).
  - `provider_type` (`VARCHAR(24) NOT NULL`, `CHECK (provider_type IN ('SPRING_AI', 'HEURISTIC_DEMO'))`).
  - `model_name` (`VARCHAR(80) NOT NULL`, e.g. `gpt-4o-mini`, `llama3.1`, or `pulseops-heuristic-v1`).
  - `summary` (`TEXT NOT NULL`), `possible_root_cause` (`TEXT NOT NULL`).
  - `confidence_score` (`INT NOT NULL`, `CHECK (confidence_score BETWEEN 0 AND 100)`).
  - `confidence_tier` (`VARCHAR(20) NOT NULL`, `CHECK (confidence_tier IN ('HIGH', 'MEDIUM', 'LOW'))`).
  - `log_correlation_pct`, `metric_alignment_pct`, `deploy_correlation_pct` (`INT NOT NULL`, `CHECK (... BETWEEN 0 AND 100)`).
  - `correlated_log_ids_json` (`JSON NOT NULL`).
- `ai_recommendations`:
  - `report_id` (`CHAR(36) NOT NULL`, FK to `ai_analysis_reports(id)` `ON DELETE CASCADE`).
  - `urgency` (`VARCHAR(20) NOT NULL`, `CHECK (urgency IN ('IMMEDIATE', 'SHORT_TERM', 'LONG_TERM'))`).
  - `title`, `rationale`, `command_text`.
- `ai_investigation_steps`:
  - `report_id` (`CHAR(36) NOT NULL`, FK to `ai_analysis_reports(id)` `ON DELETE CASCADE`).
  - `title`, `description`, `completed` (`TINYINT(1) NOT NULL DEFAULT 0`), `completed_by_user_id`, `completed_at`.

---

## 4. Flyway Migration Plan (MySQL 8.4)

| Version | File | Description |
| :--- | :--- | :--- |
| `V1` | `V1__init_core_schema.sql` | **Implemented:** `workspace_settings`, `users`, `refresh_tokens`, core indexes, and the initial singleton workspace row |
| `V2` | `V2__init_observability_schema.sql` | **Planned for Phase 3:** `monitored_services`, `metric_points`, `log_entries` |
| `V3` | `V3__init_incidents_and_ai_schema.sql` | **Planned for Phase 3:** incidents, timelines, and AI analysis tables |
| `V4` | `V4__indexes_and_constraints.sql` | **Future proposal:** indexes/constraints for later domains; do not recreate the singleton workspace row or duplicate indexes already created by V1 |

Only V1 currently exists in the repository. V2–V4 are roadmap entries, not existing migrations or Phase 2 requirements; validate and revise their contents when their owning domains are implemented.

> **Demo Seed Separation:** Demo records are inserted programmatically by `DemoDataSeeder` (only when `pulseops.demo.enabled=true` and `monitored_services` is empty), never in Flyway migrations, so clean production forks start with zero fake incidents or logs.

---

## 5. Data Retention & Indexing Considerations

- **Metric & Log Pruning:** Scheduled Spring `@Scheduled` cleanup job (configurable via `PULSEOPS_RETENTION_DAYS`, default `30` days) removes aged `metric_points` and `log_entries` in bounded batches (`DELETE ... LIMIT 1000`) to avoid InnoDB lock contention.
- **Incident History:** Incidents, timelines, and AI reports are retained indefinitely unless archived/deleted by an `ADMIN`.
- **No Sensitive Data in Logs:** `payload_json` ingestion sanitizers strip `Authorization`, `Cookie`, and password keys before persistence.
