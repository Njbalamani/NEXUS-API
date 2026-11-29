# NEXUS-API Repository

Enterprise-grade API Management & Developer Ecosystem project by **N J Bala Manikantan**.

This repository hosts the full NEXUSAPI platform in the [`Nexus-Api/`](./Nexus-Api/) directory, including backend, frontend, deployment, scripts, and documentation.

## Repository Layout

| Path | Purpose |
|---|---|
| [`Nexus-Api/`](./Nexus-Api/) | Complete NEXUSAPI application source and deployment assets |
| [`Nexus-Api/backend/`](./Nexus-Api/backend/) | Spring Boot multi-module backend |
| [`Nexus-Api/frontend/`](./Nexus-Api/frontend/) | React + TypeScript + Vite dashboard |
| [`Nexus-Api/deploy/`](./Nexus-Api/deploy/) | Docker Compose production-like stack |
| [`Nexus-Api/docs/`](./Nexus-Api/docs/) | Architecture, operations, and API guide |
| [`LICENSE`](./LICENSE) | Repository MIT license |

## Solution Overview

```mermaid
flowchart LR
    Dev[Developers / Consumers] --> UI[React Control Plane]
    Dev --> GW[Gateway /gateway/**]
    UI --> API[Spring Boot Platform API]
    GW --> API
    API --> DB[(PostgreSQL / H2)]
    API --> Cache[(Redis / In-memory)]
    API --> Bus[(Kafka / Local events)]
    GW --> Upstream[Upstream APIs]
    API --> Obs[Analytics / Audit / Testing]
```

## Quick Start

### 1) Clone

```bash
git clone https://github.com/Njbalamani/NEXUS-API.git
cd NEXUS-API/Nexus-Api
```

### 2) Windows Local Run

```powershell
.\scripts\build.ps1
.\scripts\run-backend.ps1
# second terminal
.\scripts\run-frontend.ps1
```

### 3) Docker Compose (Production-like)

```powershell
docker compose -f deploy/docker-compose.yml up --build
```

## Access Points

| Service | URL | Notes |
|---|---|---|
| Frontend (local dev) | `http://localhost:5173` | Vite dev server |
| Frontend (Docker) | `http://localhost:3000` | Nginx container |
| Backend API | `http://localhost:8080` | Spring Boot |
| Swagger UI | `http://localhost:8080/swagger-ui.html` | OpenAPI docs |
| Health | `http://localhost:8080/actuator/health` | Actuator health |

## Default Bootstrap Admin (Local/Compose defaults)

| Field | Value |
|---|---|
| Email | `admin@nexusapi.local` |
| Password | `ChangeMe123!` |

> Change default credentials and secrets before exposing the platform.

## Documentation

- [Project README](./Nexus-Api/README.md)
- [Architecture](./Nexus-Api/docs/architecture.md)
- [Operations](./Nexus-Api/docs/operations.md)
- [API Guide](./Nexus-Api/docs/api-guide.md)

## License

MIT License © 2026 [N J Bala Manikantan](./LICENSE).
