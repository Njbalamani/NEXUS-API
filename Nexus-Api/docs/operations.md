# Operations

## Local development data

The development profile uses H2 and seeds an administrator account on startup:

- `admin@nexusapi.local`
- `ChangeMe123!`

Change the password immediately in any shared environment.

## Health checks

- Backend: `http://localhost:8080/actuator/health`
- Frontend Docker: `http://localhost:3000`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

## Logs

Local backend run output is written to the terminal. Docker logs:

```powershell
docker compose -f deploy/docker-compose.yml logs -f backend
docker compose -f deploy/docker-compose.yml logs -f frontend
```

## Common issues

### PowerShell blocks npm.ps1

Use `npm.cmd` or the scripts in `scripts/`.

### JVM memory pressure

Use `scripts/run-backend.ps1`, which applies a 384 MB heap, serial GC, and a 256 MB metaspace cap.

### Maven cannot download dependencies after a Desktop move

The project-local Maven cache is `D:\NexusAPI\.m2-repository` and wrapper cache is `D:\NexusAPI\.m2`. `scripts/dev-env.ps1` sets `MAVEN_USER_HOME`, `JAVA_HOME`, and the required JVM options.

## Backup

Persisted state in Compose lives in the `postgres_data` Docker volume. Back it up with standard PostgreSQL tooling before upgrades.

## Security reminders

- Replace `JWT_SECRET` and `HMAC_MASTER_SECRET` in production.
- Replace the bootstrap admin password.
- Restrict `CORS_ALLOWED_ORIGINS`.
- Terminate TLS at a reverse proxy or load balancer.
