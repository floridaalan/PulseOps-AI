# PulseOps AI — REST API Specification

## 1. Conventions & Cross-Cutting Rules

- **Base Path:** `/api/v1`
- **Content-Type:** `application/json`
- **Timestamps:** ISO-8601 UTC (`2026-12-13T12:04:18.412Z`) — frontend handles relative display (`4m ago`) and UTC formatting.
- **Numeric Values:** Returned raw (`99.982`, `0.42`, `128`, `94`) rather than pre-formatted display strings.
- **Authentication:** `Authorization: Bearer <access_jwt>` for protected routes; refresh token delivered via `HttpOnly`, `SameSite=Lax` cookie (or refresh endpoint payload for non-browser clients).
- **Error Format:** RFC 7807 `application/problem+json` via Spring Boot `ProblemDetail`:

```json
{
  "type": "https://pulseops.local/errors/validation",
  "title": "Validation Failed",
  "status": 400,
  "detail": "One or more request fields are invalid.",
  "instance": "/api/v1/setup/admin",
  "timestamp": "2026-12-13T12:05:00Z",
  "errors": {
    "password": "Must be at least 12 characters"
  }
}
```

### Role-Based Access Control (RBAC) Matrix
| Role | Capabilities |
| :--- | :--- |
| `VIEWER` | Read-only access to Overview, Incidents, Log Explorer, and AI Analysis reports |
| `ENGINEER` | All `VIEWER` permissions + acknowledge/assign/resolve incidents, add timeline notes, trigger AI re-analysis, toggle investigation steps |
| `ADMIN` | All `ENGINEER` permissions + manage users, toggle registration policy, update workspace settings |

---

## 2. System Bootstrap & First-Admin Setup (Public)

### `GET /api/v1/system/status`
Returns installation capabilities and bootstrap state so the React app knows whether to render `/setup`, `/login`, optional tabs, and integration badges.

**Response `200 OK`:**
```json
{
  "setupRequired": true,
  "registrationEnabled": false,
  "demoMode": true,
  "workspace": {
    "name": "PulseOps AI",
    "environmentLabel": "Production",
    "regionLabel": "prod · us-east-1"
  },
  "integrations": {
    "prometheusEnabled": false,
    "lokiEnabled": false,
    "aiEnabled": false
  },
  "oauthProviders": []
}
```
> **Note:** `oauthProviders` is always `[]` in v1 unless SAML/GitHub OAuth is explicitly planned and configured. The Stitch `SAML SSO` and `GitHub` buttons remain hidden when `oauthProviders` is empty.

### `POST /api/v1/setup/admin`
One-time endpoint to create the initial `ADMIN` account and mark installation setup complete.

**Request:**
```json
{
  "fullName": "Elena Vance",
  "email": "elena.vance@acme-cloud.io",
  "password": "CorrectHorseBatteryStaple99!",
  "workspaceName": "Acme Cloud SRE",
  "environmentLabel": "Production",
  "regionLabel": "prod · us-east-1"
}
```
**Responses:**
- `201 Created`: Returns auth session (`accessToken`, `user`, `workspace`). Permanently locks `/api/v1/setup/**`.
- `400 Bad Request`: Password policy (`>= 12` chars) or email validation failed.
- `409 Conflict`: Setup has already been completed (`setupRequired === false`).

---

## 3. Authentication & Session Endpoints

### `POST /api/v1/auth/login` (Public)
**Request:** `{ "email": "elena.vance@acme-cloud.io", "password": "..." }`
**Response `200 OK`:**
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresInSeconds": 900,
  "user": {
    "id": "b6d9f1a0-...",
    "email": "elena.vance@acme-cloud.io",
    "fullName": "Elena Vance",
    "avatarInitials": "EV",
    "role": "ADMIN"
  }
}
```
*(Sets `pulseops_refresh` `HttpOnly` cookie on response.)*

### `POST /api/v1/auth/register` (Conditional Public)
- Active **only** when `setupRequired === false` **and** `registrationEnabled === true`.
- Assigns role `VIEWER` strictly (ignores any client-supplied role).
- Returns `403 Forbidden` when public registration is disabled (default).

### `POST /api/v1/auth/refresh` (Public with Refresh Cookie)
Rotates the refresh token in `refresh_tokens` and issues a new short-lived access JWT. Returns `401 Unauthorized` if revoked or expired.

### `POST /api/v1/auth/logout` (Authenticated or Refresh Cookie)
Revokes the active refresh token (`revoked_at = now()`) and clears the cookie. Returns `204 No Content`.

### `GET /api/v1/auth/me` (Authenticated: `VIEWER+`)
Returns current `user` profile and `workspace` summary.

---

## 4. Workspace & User Administration (`ADMIN` Only)

### `GET /api/v1/workspace` (`VIEWER+`) / `PATCH /api/v1/workspace` (`ADMIN`)
Updates `name`, `environmentLabel`, `regionLabel`, and `registrationEnabled`.

### `GET /api/v1/users` (`ADMIN`)
Lists workspace users (never returns `passwordHash`).

### `POST /api/v1/users` (`ADMIN`)
Provisions a new user with explicit `role` (`ADMIN | ENGINEER | VIEWER`), `fullName`, `email`, and temporary password.

### `PATCH /api/v1/users/{userId}` (`ADMIN`)
Updates user `role` or `status` (`ACTIVE | DISABLED`). Prevents an `ADMIN` from disabling or demoting the last remaining active `ADMIN`.

---

## 5. Overview Dashboard Endpoints (`VIEWER+`)

### `GET /api/v1/dashboard/overview?env=Production&range=24h`
Powers `overview_dashboard/code.html` in a single coordinated query (polled every `5s` by TanStack Query when Live mode is active).

**Query Parameters:**
- `env`: e.g. `Production` (defaults to workspace `environmentLabel`)
- `range`: `1h | 6h | 24h | 7d` (default `24h`)

**Response `200 OK`:**
```json
{
  "environment": "Production",
  "range": "24h",
  "telemetrySource": "DEMO",
  "kpis": {
    "apiAvailabilityPct": 99.982,
    "apiAvailabilityDeltaPct": 0.014,
    "slaTargetPct": 99.95,
    "errorRate5xxPct": 0.42,
    "errorRateDeltaPct": 0.18,
    "errorHotspotService": "checkout-api",
    "avgResponseTimeMs": 128,
    "avgResponseTimeDeltaMs": -14,
    "p95LatencyMs": 312,
    "activeIncidentCounts": {
      "total": 4,
      "critical": 1,
      "high": 2,
      "medium": 1,
      "low": 0
    }
  },
  "chart": {
    "peakRequestsPerMin": 48240,
    "peakTimestampUtc": "2026-12-13T11:00:00Z",
    "avgRequestsPerMin": 34890,
    "errorPeakPerMin": 214,
    "series": [
      {
        "timestampUtc": "2026-12-13T00:00:00Z",
        "requests2xx": 24100,
        "errors5xx": 18,
        "isAnomaly": false
      }
    ]
  },
  "services": [
    {
      "id": "e1...",
      "slug": "checkout-api",
      "displayName": "checkout-api",
      "region": "us-east-1",
      "status": "CRITICAL",
      "uptimePct": 98.410,
      "p95LatencyMs": 842,
      "errorRatePct": 2.14
    }
  ],
  "recentIncidents": [
    {
      "incidentKey": "INC-4821",
      "title": "Checkout API 502 Bad Gateway Spike",
      "serviceSlug": "checkout-api",
      "severity": "CRITICAL",
      "status": "INVESTIGATING",
      "detectedAt": "2026-12-13T12:04:18Z",
      "hasAiAnalysis": true
    }
  ]
}
```

---

## 6. Incident Management Endpoints

### `GET /api/v1/incidents` (`VIEWER+`)
**Query Params:** `q` (search key/title/service), `severity` (`ALL|CRITICAL|HIGH|MEDIUM|LOW`), `status` (`ALL|OPEN|INVESTIGATING|RESOLVED`), `sort` (`newest|severity`), `page` (`0`), `size` (`20`).

**Response `200 OK`:** Spring Data page wrapper (`content`, `page`, `size`, `totalElements`, `totalPages`) + `activeCount` for sidebar badge sync.

### `GET /api/v1/incidents/{incidentKey}` (`VIEWER+`)
Returns full incident details, assignee info, and ordered `timeline` events (`eventTimeUtc`, `eventType`, `actorLabel`, `summary`).

### `PATCH /api/v1/incidents/{incidentKey}` (`ENGINEER` or `ADMIN`)
Updates incident state and automatically appends an `incident_timeline_events` audit entry.
**Request (all fields optional):**
```json
{
  "status": "RESOLVED",
  "assigneeUserId": "b6d9f1a0-...",
  "resolutionNote": "Rolled back checkout-api to v2.40.8"
}
```
**Validation Rules:** Rejects invalid transitions (e.g. empty/no-op updates) with `400 Bad Request`.

### `POST /api/v1/incidents/{incidentKey}/timeline` (`ENGINEER` or `ADMIN`)
Appends a manual SRE `NOTE` event to the incident timeline.

---

## 7. Log Explorer Endpoints (`VIEWER+`)

### `GET /api/v1/logs`
Queries either `LokiLogAdapter` (when `LOKI_ENABLED=true`) or `DemoLogAdapter` (`log_entries` table).

**Query Params:** `q`, `level` (`ALL|ERROR|WARN|INFO|DEBUG`), `service` (`ALL` or service slug), `traceId`, `from` (ISO UTC), `to` (ISO UTC), `page` (`0`), `size` (`50`).

**Response `200 OK`:**
```json
{
  "source": "DEMO",
  "content": [
    {
      "id": "a7b1...",
      "timestampUtc": "2026-12-13T12:04:18.412Z",
      "level": "ERROR",
      "service": "checkout-api",
      "traceId": "tr_9f82c10a4b7e2d11",
      "pod": "checkout-api-7d9f8c4b2-xk9q2",
      "httpStatus": "502 Bad Gateway",
      "message": "PoolExhaustedException: Timeout waiting for idle PgBouncer connection after 5000ms",
      "payload": {
        "level": "ERROR",
        "service": "checkout-api",
        "release": "v2.41.0",
        "db.pool.active": 500,
        "db.pool.max": 500
      }
    }
  ],
  "page": 0,
  "size": 50,
  "totalElements": 6,
  "totalPages": 1
}
```

---

## 8. AI Incident Analysis Endpoints

### `GET /api/v1/incidents/{incidentKey}/ai-analysis` (`VIEWER+`)
Returns the latest `AiAnalysisReport` for the incident (or generates an initial heuristic/AI report on demand if none exists yet).

**Response `200 OK`:**
```json
{
  "reportId": "c4f2...",
  "incidentKey": "INC-4821",
  "providerType": "HEURISTIC_DEMO",
  "modelName": "pulseops-heuristic-v1",
  "generatedAt": "2026-12-13T12:06:02Z",
  "summary": "Starting at 12:04:18 UTC, checkout-api pods in us-east-1 began returning HTTP 502 responses...",
  "possibleRootCause": "PgBouncer connection pool saturation triggered by unclosed database transactions...",
  "confidence": {
    "score": 94,
    "tier": "HIGH",
    "logCorrelationPct": 98,
    "metricAlignmentPct": 92,
    "deployCorrelationPct": 91
  },
  "relevantLogs": [
    {
      "id": "a7b1...",
      "timestampUtc": "2026-12-13T12:04:18.412Z",
      "level": "ERROR",
      "service": "checkout-api",
      "message": "PoolExhaustedException: Timeout waiting for idle PgBouncer connection after 5000ms (active=500/500)"
    }
  ],
  "recommendations": [
    {
      "id": "rec-1",
      "sortOrder": 1,
      "title": "1. Roll back checkout-api to release v2.40.8",
      "urgency": "IMMEDIATE",
      "rationale": "Reverts the unclosed transaction wrapper in OrderRepo.createTx and restores normal connection release.",
      "commandText": "kubectl rollout undo deployment/checkout-api -n prod --to-revision=42"
    }
  ],
  "investigationSteps": [
    {
      "id": "step-1",
      "sortOrder": 1,
      "title": "Verify PgBouncer active connection count",
      "description": "Confirm pool saturation drops below 40% after rollback.",
      "completed": true
    }
  ]
}
```

### `POST /api/v1/incidents/{incidentKey}/ai-analysis/rerun` (`ENGINEER` or `ADMIN`)
Triggers a fresh analysis using `SpringAiAnalyzerAdapter` (if `AI_ENABLED=true`) or `FallbackHeuristicAnalyzerAdapter`, stores a new `AiAnalysisReport`, and records an `AI_CORRELATED` timeline event.

### `PATCH /api/v1/incidents/{incidentKey}/ai-analysis/steps/{stepId}` (`ENGINEER` or `ADMIN`)
**Request:** `{ "completed": true }` — persists checklist progress for the team.

---

## 9. Health & Operational Endpoints

- `GET /actuator/health` (Public: status `UP`/`DOWN` only; component details restricted via `management.endpoint.health.show-details=when_authorized`).
- `GET /actuator/prometheus` (Restricted or scraped inside private Docker network when Prometheus is enabled).
