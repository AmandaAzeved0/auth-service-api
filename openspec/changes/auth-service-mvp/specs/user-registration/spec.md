## ADDED Requirements

### Requirement: User can register with email and password
The system SHALL allow new users to register by providing name, email, and password via `POST /auth/register`. The endpoint SHALL be public (no authentication required). Upon successful registration, the system SHALL return the created user data with HTTP 201.

#### Scenario: Successful registration
- **WHEN** a user sends a valid registration request with name, email, and password
- **THEN** the system SHALL create a new user with role `USER`, `email_verified` as `false`, password stored as BCrypt hash (strength 12), and return `{ id, name, email, role, createdAt }` with HTTP 201

#### Scenario: Duplicate email
- **WHEN** a user attempts to register with an email that already exists in the system
- **THEN** the system SHALL return HTTP 409 with error code `USER_ALREADY_EXISTS`

#### Scenario: Invalid email format
- **WHEN** a user attempts to register with an email that does not conform to RFC 5322
- **THEN** the system SHALL return HTTP 422 with error code `VALIDATION_ERROR` and details indicating the invalid field

### Requirement: Password must meet strength requirements
The system SHALL enforce password strength rules: minimum 8 characters, at least 1 uppercase letter, 1 lowercase letter, 1 number, and 1 special character.

#### Scenario: Weak password rejected
- **WHEN** a user attempts to register with a password that does not meet all strength requirements
- **THEN** the system SHALL return HTTP 422 with error code `VALIDATION_ERROR` and details describing which rules were violated

#### Scenario: Strong password accepted
- **WHEN** a user provides a password meeting all strength requirements
- **THEN** the system SHALL accept the password and store it as a BCrypt hash with strength 12
