## ADDED Requirements

### Requirement: User can login with email and password
The system SHALL authenticate users via `POST /auth/login` with email and password. Upon successful authentication, the system SHALL return an access token (JWT) and a refresh token.

#### Scenario: Successful login
- **WHEN** a user provides valid email and password
- **THEN** the system SHALL return HTTP 200 with `{ accessToken, refreshToken, expiresIn: 900, tokenType: "Bearer" }`

#### Scenario: Invalid credentials
- **WHEN** a user provides an incorrect email or password
- **THEN** the system SHALL return HTTP 401 with error code `INVALID_CREDENTIALS` without revealing whether the email or password was wrong

### Requirement: Access token is a JWT signed with RS256
The system SHALL issue access tokens as JWTs signed with RS256 using an RSA 2048-bit private key obtained from HashiCorp Vault (`secret/auth-service/jwt-keys`). The token SHALL expire in 15 minutes and contain claims: `sub` (user UUID), `email`, `name`, `roles`, `iat`, `exp`, `iss` ("auth-service").

#### Scenario: JWT contains required claims
- **WHEN** a user successfully authenticates
- **THEN** the issued JWT SHALL contain `sub`, `email`, `name`, `roles`, `iat`, `exp`, and `iss` claims

#### Scenario: JWT is verifiable with public key
- **WHEN** any service has the RSA public key
- **THEN** it SHALL be able to verify the JWT signature without contacting the auth service

### Requirement: Refresh token with automatic rotation
The system SHALL issue refresh tokens as opaque UUIDs stored as SHA-256 hashes in the database with a 7-day expiration. When a refresh token is used via `POST /auth/refresh`, the system SHALL revoke the used token and issue a new pair (access + refresh).

#### Scenario: Successful token refresh
- **WHEN** a user sends a valid, non-revoked, non-expired refresh token to `POST /auth/refresh`
- **THEN** the system SHALL revoke the used refresh token and return a new access token and new refresh token

#### Scenario: Expired refresh token
- **WHEN** a user sends an expired refresh token
- **THEN** the system SHALL return HTTP 401 with error code `INVALID_REFRESH_TOKEN`

#### Scenario: Reuse of revoked refresh token (theft detection)
- **WHEN** a previously revoked refresh token is used
- **THEN** the system SHALL revoke ALL refresh tokens belonging to that user (possible token theft) and return HTTP 401

### Requirement: User can logout
The system SHALL allow authenticated users to revoke their refresh token via `POST /auth/logout`, requiring a valid access token (Bearer) in the Authorization header.

#### Scenario: Successful logout
- **WHEN** an authenticated user sends a logout request with their refresh token
- **THEN** the system SHALL revoke the refresh token, optionally blacklist the access token in Redis until its expiration, and return HTTP 204

### Requirement: Stateless JWT validation
The system SHALL validate access tokens without database queries. JWT signature verification SHALL use the RSA public key. Token expiration SHALL be checked from the `exp` claim.

#### Scenario: Valid token grants access
- **WHEN** a request includes a valid, non-expired JWT in the Authorization header
- **THEN** the system SHALL grant access to the protected resource

#### Scenario: Expired token denied
- **WHEN** a request includes an expired JWT
- **THEN** the system SHALL return HTTP 401 with error code `UNAUTHORIZED`

#### Scenario: Blacklisted token denied
- **WHEN** a request includes a JWT that has been blacklisted in Redis (post-logout)
- **THEN** the system SHALL return HTTP 401
