## ADDED Requirements

### Requirement: Authenticated user can change password
The system SHALL allow authenticated users to change their password via `POST /auth/password/change`, requiring the current password for verification.

#### Scenario: Successful password change
- **WHEN** an authenticated user provides their correct current password and a valid new password
- **THEN** the system SHALL update the password hash, revoke all refresh tokens for that user, and return HTTP 204

#### Scenario: Incorrect current password
- **WHEN** an authenticated user provides an incorrect current password
- **THEN** the system SHALL return HTTP 400 with error code `INVALID_PASSWORD`

#### Scenario: New password same as current
- **WHEN** an authenticated user provides a new password identical to the current one
- **THEN** the system SHALL return HTTP 422 with a validation error

#### Scenario: New password does not meet strength requirements
- **WHEN** an authenticated user provides a new password that violates strength rules
- **THEN** the system SHALL return HTTP 422 with error code `VALIDATION_ERROR`

### Requirement: User can request password reset via email
The system SHALL allow users to request a password reset via `POST /auth/password/forgot`. The system SHALL generate a UUID token (stored as SHA-256 hash, 30-minute expiration) and send a reset link via email. The endpoint SHALL always return HTTP 200 regardless of whether the email exists (prevent user enumeration).

#### Scenario: Reset requested for existing email
- **WHEN** a user requests a password reset for a registered email
- **THEN** the system SHALL generate a reset token, revoke previous reset tokens for that user, send an email with the reset link, and return HTTP 200

#### Scenario: Reset requested for non-existing email
- **WHEN** a user requests a password reset for an email not in the system
- **THEN** the system SHALL return HTTP 200 with the same message (no enumeration leak)

#### Scenario: Rate limiting on forgot password
- **WHEN** more than 3 reset requests are made for the same email within 1 hour
- **THEN** the system SHALL return HTTP 429

### Requirement: User can reset password with valid token
The system SHALL allow users to set a new password via `POST /auth/password/reset` using a valid, unused, non-expired token received by email.

#### Scenario: Successful password reset
- **WHEN** a user provides a valid reset token and a new password meeting strength requirements
- **THEN** the system SHALL update the password, mark the token as used, revoke all refresh tokens, and return HTTP 204

#### Scenario: Invalid or expired reset token
- **WHEN** a user provides an invalid, used, or expired reset token
- **THEN** the system SHALL return HTTP 400 with error code `INVALID_RESET_TOKEN`
