## ADDED Requirements

### Requirement: Docker Compose orchestrates all services
The system SHALL provide a `docker-compose.yml` that starts 4 services: the application (multi-stage build), PostgreSQL 16, Redis 7, and HashiCorp Vault (dev mode). Running `docker-compose up` SHALL be sufficient to have the full environment operational.

#### Scenario: Full environment startup
- **WHEN** a developer runs `docker-compose up`
- **THEN** all 4 services SHALL start with PostgreSQL and Redis health-checked, Vault in dev mode, and the application connected to all dependencies

#### Scenario: Service dependency order
- **WHEN** the application container starts
- **THEN** it SHALL wait for PostgreSQL and Redis health checks to pass before accepting connections

### Requirement: Flyway manages database migrations
The system SHALL use Flyway to manage database schema migrations. Migrations SHALL execute automatically on application startup. The MVP SHALL include 3 migrations: V1 (users table), V2 (refresh_tokens table), V3 (password_reset_tokens table).

#### Scenario: Automatic migration on startup
- **WHEN** the application starts and connects to PostgreSQL
- **THEN** Flyway SHALL execute all pending migrations in order

#### Scenario: Idempotent re-runs
- **WHEN** the application restarts and migrations have already been applied
- **THEN** Flyway SHALL skip already-applied migrations without errors

### Requirement: Vault manages all secrets
The system SHALL obtain all secrets (database credentials, JWT RSA keys, SMTP config, Redis password) from HashiCorp Vault KV v2 at `secret/auth-service/*`. No secrets SHALL appear in `application.yml`, `.env` files, or environment variables (except Vault connection URI and auth token for dev).

#### Scenario: Vault secrets injected on startup
- **WHEN** the application starts with `spring-cloud-vault` configured
- **THEN** it SHALL read secrets from Vault and inject them as Spring properties

#### Scenario: Vault init script populates dev secrets
- **WHEN** the dev environment starts for the first time
- **THEN** the `scripts/vault-init.sh` script SHALL populate all required secrets in Vault (database URL/credentials, RSA key pair, SMTP config, Redis config)

### Requirement: Structured JSON logging
The system SHALL output all logs in JSON format via SLF4J + Log4j2. Each log entry SHALL include `timestamp`, `level`, `traceId`, and `userId` (when authenticated). The system SHALL NEVER log passwords, tokens, or personal data.

#### Scenario: Log entry format
- **WHEN** any log event is emitted
- **THEN** it SHALL be formatted as a JSON object with at minimum `timestamp`, `level`, and `message` fields

### Requirement: Health check endpoint
The system SHALL expose `/actuator/health` that reports the status of PostgreSQL, Redis, and Vault connectivity.

#### Scenario: All dependencies healthy
- **WHEN** PostgreSQL, Redis, and Vault are reachable
- **THEN** `/actuator/health` SHALL return HTTP 200 with status `UP`

#### Scenario: Dependency unavailable
- **WHEN** any dependency (PostgreSQL, Redis, or Vault) is unreachable
- **THEN** `/actuator/health` SHALL return HTTP 503 with status `DOWN` and indicate which component is failing

### Requirement: OpenAPI documentation
The system SHALL expose Swagger UI at `/swagger-ui.html` with all endpoints documented, including request/response examples and error codes, via SpringDoc OpenAPI.

#### Scenario: Swagger UI accessible
- **WHEN** a developer navigates to `/swagger-ui.html`
- **THEN** all 9 MVP endpoints SHALL be listed with descriptions, request bodies, response schemas, and authentication requirements
