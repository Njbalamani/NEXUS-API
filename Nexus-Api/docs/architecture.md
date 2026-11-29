# Architecture

## System view

```mermaid
flowchart LR
  UI[React dashboard] --> API[Spring Boot application]
  Dev[Developer client] --> GW[/gateway]
  API --> DB[(PostgreSQL / H2)]
  API --> Cache[(Redis / in-memory)]
  API --> Bus[(Kafka / local events)]
  GW --> API
  GW --> Upstream[Configured upstream APIs]
  API --> Analytics[Analytics aggregation]
  Analytics --> DB
```

## Backend layers

1. `common` contains cross-cutting contracts: error envelopes, pagination, events, roles, rate limiting contract.
2. `persistence` owns all JPA entities and repositories.
3. `platform` implements security, JWT issuance and validation, HMAC signing, audit events, cache and rate limiting.
4. Feature modules expose domain endpoints and services:
   - `identity`: authentication, organizations, users, teams, projects, API keys.
   - `catalog`: API metadata, OpenAPI validation, versions, plans, routes.
   - `subscriptions`: requests, approvals, lifecycle, quota state.
   - `gateway`: request validation, auth, rate limit, quota, canary routing, proxying.
   - `analytics`: persisted request logs, aggregation, reporting.
   - `testing`: real request execution and endpoint health checks.
   - `admin`: platform governance and audit trails.
5. `app` wires all modules, Flyway migrations, bootstrap data, OpenAPI documentation and actuator.

## Gateway request flow

```text
Client request
  -> resolve API key or JWT
  -> load active subscription
  -> match published route by method and path
  -> validate required query parameters
  -> apply per-key rate limit
  -> apply monthly quota
  -> select primary or canary upstream
  -> forward request with RestClient
  -> persist ApiRequestLog
  -> publish analytics event
  -> return upstream response
```

## Security model

- User passwords are BCrypt hashes.
- Access and refresh tokens are signed JWTs using HMAC-SHA256.
- OAuth token endpoint supports password, refresh token and client credentials grants.
- API keys are stored as hashes with prefix and last four characters retained for display.
- HMAC clients sign `timestamp`, `method`, `path`, and Base64-encoded body.
- Admin endpoints require `ROLE_ADMIN`.
- Provider actions are scoped to the authenticated user's organization.

## Environments

### Development

- H2 in-memory database.
- Redis disabled; in-memory cache and rate limiter used.
- Kafka disabled; local Spring events used.
- Flyway disabled by default because Hibernate creates the schema.

### Production

- PostgreSQL with Flyway-managed schema.
- Redis-backed cache and rate limiting.
- Kafka-backed analytics events.
- Docker Compose provisions all dependencies.
