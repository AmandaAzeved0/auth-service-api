## ADDED Requirements

### Requirement: Login endpoint is rate-limited by IP
The system SHALL enforce rate limiting on `POST /auth/login`: maximum 5 attempts per minute per IP address, tracked via Redis.

#### Scenario: Within rate limit
- **WHEN** a client makes fewer than 5 login attempts per minute from the same IP
- **THEN** the system SHALL process the requests normally

#### Scenario: Rate limit exceeded
- **WHEN** a client exceeds 5 login attempts per minute from the same IP
- **THEN** the system SHALL return HTTP 429 with error code `RATE_LIMIT_EXCEEDED`, a descriptive message, and a `retryAfter` field indicating seconds until the limit resets

### Requirement: Account lockout after consecutive failures
The system SHALL lock a user account for 15 minutes after 5 consecutive failed login attempts for the same user, regardless of source IP.

#### Scenario: Account locked after consecutive failures
- **WHEN** 5 consecutive failed login attempts occur for the same user account
- **THEN** the system SHALL block login attempts for that account for 15 minutes, returning HTTP 429

#### Scenario: Successful login resets failure counter
- **WHEN** a user logs in successfully
- **THEN** the system SHALL reset the consecutive failure counter for that account

### Requirement: Forgot password endpoint is rate-limited by email
The system SHALL enforce rate limiting on `POST /auth/password/forgot`: maximum 3 requests per email per hour, tracked via Redis.

#### Scenario: Forgot password rate limit exceeded
- **WHEN** more than 3 forgot-password requests are made for the same email within 1 hour
- **THEN** the system SHALL return HTTP 429
