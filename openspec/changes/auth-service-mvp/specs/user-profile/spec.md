## ADDED Requirements

### Requirement: Authenticated user can view their profile
The system SHALL return the authenticated user's profile data via `GET /auth/me`, requiring a valid access token.

#### Scenario: Successful profile retrieval
- **WHEN** an authenticated user requests their profile
- **THEN** the system SHALL return HTTP 200 with `{ id, name, email, role, emailVerified, createdAt, updatedAt }`

#### Scenario: Unauthenticated request
- **WHEN** a request is made without a valid access token
- **THEN** the system SHALL return HTTP 401 with error code `UNAUTHORIZED`

### Requirement: Authenticated user can update their profile
The system SHALL allow authenticated users to update their name and avatar URL via `PUT /auth/me`. Email SHALL NOT be editable through this endpoint.

#### Scenario: Successful profile update
- **WHEN** an authenticated user sends updated name and/or avatar URL
- **THEN** the system SHALL update the fields and return HTTP 200 with the updated profile

#### Scenario: Attempt to change email via profile update
- **WHEN** an authenticated user includes an email field in the update request
- **THEN** the system SHALL ignore the email field and only update name and avatar URL
