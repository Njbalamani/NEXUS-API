# NEXUSAPI

> Enterprise API Management & Developer Ecosystem — secure gateway, catalog, subscriptions, analytics, testing, and admin control plane.

**Author / Maintainer:** N J Bala Manikantan  
**License:** MIT (see [`LICENSE`](./LICENSE))  
**Project Root:** `Nexus-Api/`

---

## Table of Contents

- [Overview](#overview)
- [Key Capabilities](#key-capabilities)
- [Architecture](#architecture)
- [Request Flow](#request-flow)
- [Project Structure](#project-structure)
- [Technology Stack](#technology-stack)
- [Getting Started](#getting-started)
- [Run Commands](#run-commands)
- [Configuration](#configuration)
- [API Surface](#api-surface)
- [Verification](#verification)
- [Operations & Security](#operations--security)
- [Documentation](#documentation)

---

## Overview

NEXUSAPI is a full-stack enterprise API platform that combines:

- **API Catalog & Versioning** — publish APIs, OpenAPI specs, plans, and routes.
- **Secure Gateway** — API key/JWT auth, rate limiting, quotas, canary routing, proxying.
- **Developer Experience** — subscriptions, API keys, testing console, analytics dashboard.
- **Governance** — organization/team/project management, admin controls, audit trails.

## Key Capabilities

| Domain | Capabilities |
|---|---|
| Identity & Access | Registration/login, JWT access/refresh, OAuth token endpoint, RBAC, API keys |
| Catalog | API definitions, versions, OpenAPI parsing, endpoints, plans, routes |
| Subscriptions | Access requests, approvals/rejections, lifecycle, quota checks |
| Gateway | Route matching, auth validation, rate limiting, quota enforcement, upstream proxy |
| Analytics | Request telemetry, summaries, trends, endpoint performance, CSV usage report |
| Testing | On-demand request execution, health checks, validation results |
| Admin | Platform summary, organization status, audit logs |

## Architecture

```mermaid
flowchart TB
    subgraph Clients
        U[Browser User]
        D[Developer / Service Client]
    end

    subgraph Frontend[Frontend - React + Vite]
        FE[Control Plane UI]
    end

    subgraph Backend[Backend - Spring Boot Multi-module]
        APP[App Module]
        ID[Identity]
        CAT[Catalog]
        SUB[Subscriptions]
        GW[Gateway]
        AN[Analytics]
        TST[Testing]
        ADM[Admin]
        PLAT[Platform: Security/Cache/Rate Limit/Events]
        PERS[Persistence: JPA Entities & Repos]
        COM[Common: Contracts/Enums/Errors]
    end

    subgraph Infra[Infrastructure]
        DB[(PostgreSQL / H2 Dev)]
        REDIS[(Redis / In-memory Dev)]
        KAFKA[(Kafka / Local Events Dev)]
        UP[Upstream APIs]
    end

    U --> FE
    FE --> APP
    D --> GW
    APP --> ID & CAT & SUB & GW & AN & TST & ADM
    ID & CAT & SUB & GW & AN & TST & ADM --> PLAT
    PLAT --> PERS
    ID & CAT & SUB & GW & AN & TST & ADM --> COM
    PERS --> DB
    PLAT --> REDIS
    PLAT --> KAFKA
    GW --> UP
```

## Request Flow

### Gateway Request Lifecycle

```mermaid
sequenceDiagram
    autonumber
    participant C as Client
    participant G as GatewayController/Service
    participant S as Security + Subscription Checks
    participant R as RateLimiter/Quota
    participant U as Upstream API
    participant A as Analytics

    C->>G: Request /gateway/** (+ API key/JWT)
    G->>S: Authenticate & resolve active subscription
    S->>G: Route + plan context
    G->>R: Check rate limit & monthly quota
    R-->>G: Allowed / Denied
    G->>U: Forward request (primary/canary)
    U-->>G: Upstream response
    G->>A: Persist log + publish event
    G-->>C: Response (status/body/headers)
```

### Subscription Approval Flow

```mermaid
flowchart LR
    A[Consumer requests plan] --> B[Subscription PENDING]
    B --> C{Provider/Admin decision}
    C -->|Approve| D[ACTIVE + Key issuance allowed]
    C -->|Reject| E[REJECTED]
    D --> F[Gateway access enabled]
```

## Project Structure

```text
Nexus-Api/
├── .github/workflows/ci.yml
├── backend/
│   ├── Dockerfile
│   ├── app/                    # Spring Boot app, config, Flyway, bootstrap
│   ├── common/                 # Shared contracts, enums, errors, events
│   ├── persistence/            # JPA entities and repositories
│   ├── platform/               # Security, JWT/HMAC, cache, rate limit, events
│   └── modules/
│       ├── admin/
│       ├── analytics/
│       ├── catalog/
│       ├── gateway/
│       ├── identity/
│       ├── subscriptions/
│       └── testing/
├── deploy/
│   └── docker-compose.yml      # Postgres, Redis, Kafka, backend, frontend
├── docs/
│   ├── api-guide.md
│   ├── architecture.md
│   └── operations.md
├── frontend/
│   ├── Dockerfile
│   ├── nginx.conf
│   └── src/                    # React pages, components, API client, context
├── scripts/                    # Windows PowerShell build/run helpers
├── mvnw, mvnw.cmd, pom.xml
└── README.md
```

### Backend Module Responsibilities

| Module | Responsibility | Key Paths |
|---|---|---|
| `backend/common` | Shared contracts, errors, events, roles, rate limiter interface | `backend/common/src/main/java` |
| `backend/persistence` | JPA entities, repositories, DB mapping | `backend/persistence/src/main/java` |
| `backend/platform` | Security, JWT, HMAC, audit, cache, rate limiting, event publishing | `backend/platform/src/main/java` |
| `backend/modules/identity` | Auth, orgs, users, teams, projects, API keys, OAuth clients | `backend/modules/identity` |
| `backend/modules/catalog` | API catalog, versions, OpenAPI parsing, plans, routes | `backend/modules/catalog` |
| `backend/modules/subscriptions` | Subscription requests, approvals, lifecycle, quota state | `backend/modules/subscriptions` |
| `backend/modules/gateway` | Secure proxy, auth/rate/quota checks, canary routing | `backend/modules/gateway` |
| `backend/modules/analytics` | Telemetry ingestion, aggregation, reports | `backend/modules/analytics` |
| `backend/modules/testing` | Test runs, endpoint health checks | `backend/modules/testing` |
| `backend/modules/admin` | Platform governance and audit APIs | `backend/modules/admin` |
| `backend/app` | Spring Boot app wiring, config, migrations, bootstrap | `backend/app` |

## Technology Stack

| Layer | Technology | Purpose |
|---|---|---|
| Backend | Java 21, Spring Boot 3.5.x, Maven | REST APIs, security, gateway, business modules |
| Persistence | Spring Data JPA, PostgreSQL/H2, Flyway | Data model and migrations |
| Infra Integrations | Redis, Kafka | Caching/rate limiting and analytics events (prod profile) |
| Frontend | React 19, TypeScript, Vite, React Router | Control plane dashboard |
| Testing | JUnit/Spring Test, Vitest | Backend and frontend automated tests |
| Packaging | Docker, Docker Compose, Nginx | Local/prod-like deployment |

## Getting Started

### Prerequisites

| Tool | Recommended Version | Used For |
|---|---|---|
| Java | 21+ runtime (build targets 21) | Backend build/run |
| Node.js | 22+ | Frontend dev/build/test |
| npm | Bundled with Node | Frontend dependency management |
| Docker Desktop | Latest with Compose | Full stack deployment |
| Python | 3.12+ (optional) | Project-local virtual env (`.venv`) |

### Installation

Clone the repository and enter the project folder:

```bash
git clone https://github.com/Njbalamani/NEXUS-API.git
cd NEXUS-API/Nexus-Api
```

#### Windows (PowerShell) - Install & Build

```powershell
# From Nexus-Api/
. .\scripts\dev-env.ps1
.\mvnw.cmd -q -DskipTests package
& "D:\nodejs\npm.cmd" --prefix frontend install --no-audit --no-fund
```

> `scripts/dev-env.ps1` configures project-local Maven cache (`.m2`), temp dir, and JVM memory flags.

#### Frontend only

```powershell
cd frontend
npm install
```

#### Backend only

```powershell
# From Nexus-Api/
. .\scripts\dev-env.ps1
.\mvnw.cmd -q -DskipTests package
```

## Run Commands

### Local Development (Windows)

```powershell
# Terminal 1 - backend
.\scripts\run-backend.ps1

# Terminal 2 - frontend
.\scripts\run-frontend.ps1
```

### Build All (Windows helper)

```powershell
.\scripts\build.ps1
```

### Docker Compose (Production-like)

```powershell
docker compose -f deploy/docker-compose.yml up --build
```

Stop stack:

```powershell
docker compose -f deploy/docker-compose.yml down
```

### Useful URLs

| Service | URL |
|---|---|
| Frontend (Vite dev) | `http://localhost:5173` |
| Frontend (Docker/Nginx) | `http://localhost:3000` |
| Backend | `http://localhost:8080` |
| Swagger UI | `http://localhost:8080/swagger-ui.html` |
| OpenAPI JSON | `http://localhost:8080/v3/api-docs` |
| Health | `http://localhost:8080/actuator/health` |

## Configuration

### Runtime Profiles

| Profile | File | Database | Cache/Rate Limit | Events | Schema |
|---|---|---|---|---|---|
| `dev` (default) | `backend/app/src/main/resources/application.yml` | H2 in-memory | In-memory | Local Spring events | Hibernate create-drop |
| `prod` | `backend/app/src/main/resources/application-prod.yml` | PostgreSQL | Redis | Kafka | Flyway |

### Important Environment Variables

| Variable | Purpose | Example / Default |
|---|---|---|
| `JWT_SECRET` | JWT signing secret | Change in production |
| `HMAC_MASTER_SECRET` | HMAC signing master secret | Change in production |
| `CORS_ALLOWED_ORIGINS` | Allowed frontend origins | `http://localhost:5173,http://localhost:3000` |
| `DB_URL` | PostgreSQL JDBC URL (prod) | `jdbc:postgresql://postgres:5432/nexusapi` |
| `DB_USER` / `DB_PASSWORD` | DB credentials (prod) | `nexusapi` / `nexusapi` |
| `REDIS_HOST` / `REDIS_PORT` | Redis connection (prod) | `redis` / `6379` |
| `KAFKA_BOOTSTRAP_SERVERS` | Kafka brokers (prod) | `kafka:9092` |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | Bootstrap admin account | `admin@nexusapi.local` / `ChangeMe123!` |

## API Surface

### Main Endpoint Groups

| Area | Base Path | Examples |
|---|---|---|
| Auth | `/api/v1/auth/**`, `/oauth/token` | login, refresh, me, oauth token |
| Organizations & Identity | `/api/v1/organizations/**`, `/api/v1/users/**`, `/api/v1/teams/**`, `/api/v1/projects/**` | tenant/user/team/project management |
| Catalog | `/api/v1/apis/**` | APIs, versions, specs, plans, routes, discovery |
| Subscriptions | `/api/v1/subscriptions/**` | request, approve/reject, lifecycle |
| API Keys | `/api/v1/api-keys/**` | create/list/revoke keys |
| Gateway | `/gateway/**` | proxied API execution |
| Analytics | `/api/v1/analytics/**` | summary, trend, usage report |
| Testing | `/api/v1/testing/**` | test runs, health checks |
| Admin | `/api/v1/admin/**` | governance, audit logs |

### Quick API Examples

```bash
# Login
curl -s http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@nexusapi.local","password":"ChangeMe123!"}'

# Current user (replace TOKEN)
curl -s http://localhost:8080/api/v1/auth/me \
  -H "Authorization: Bearer TOKEN"
```

More examples: [`docs/api-guide.md`](./docs/api-guide.md)

## Verification

### Recommended Checks

```powershell
# Backend build/tests (from Nexus-Api/)
. .\scripts\dev-env.ps1
.\mvnw.cmd -q clean package

# Frontend tests/build
& "D:\nodejs\npm.cmd" --prefix frontend test
& "D:\nodejs\npm.cmd" --prefix frontend run build

# Docker compose validation
docker compose -f deploy/docker-compose.yml config --quiet
```

### CI

GitHub Actions workflow: `.github/workflows/ci.yml` (backend + frontend validation on push/PR).

## Operations & Security

| Topic | Guidance |
|---|---|
| Default admin | Change `admin@nexusapi.local / ChangeMe123!` immediately outside local dev |
| Secrets | Replace `JWT_SECRET` and `HMAC_MASTER_SECRET` in all shared/prod environments |
| CORS | Restrict `CORS_ALLOWED_ORIGINS` to trusted domains |
| TLS | Terminate TLS at reverse proxy/load balancer in production |
| Logs | Use `docker compose ... logs -f backend/frontend` in compose deployments |
| Maven cache | Project-local caches: `.m2/` and `.m2-repository/` (Windows scripts set env) |

See [`docs/operations.md`](./docs/operations.md) for more.

## Documentation

- [`docs/architecture.md`](./docs/architecture.md) — system and gateway architecture
- [`docs/api-guide.md`](./docs/api-guide.md) — curl-based API walkthrough
- [`docs/operations.md`](./docs/operations.md) — local ops, troubleshooting, security notes

## License

Copyright (c) 2026 **N J Bala Manikantan**.

Licensed under the [MIT License](./LICENSE).
