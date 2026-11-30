# DevSphere Phase 4 Backend Implementation Report

## Implemented

- Java 21 / Spring Boot 3.5 REST backend in `backend/`, using Spring Web, Security, Validation, JDBC, MySQL Connector/J, BCrypt, JUnit 5, and Mockito.
- Layered configuration, controllers, DTOs, domain records/enums, repositories, services, session security, centralized API errors, and file-storage utilities.
- Server-side session login/logout/current-user, registration with validation and duplicate handling, BCrypt cost 12, CSRF protection, and CORS for local Next.js development origins.
- Developer profile read/update, skills, public profile visibility, profile completion.
- Project CRUD and owner/member operations.
- Project file metadata, upload/download/rename/description/replacement/delete, generated filenames, allowlist, size cap, safe normalized storage paths, symlink checks, and owner/uploader authorization.
- Issue listing/filtering, creation/update/details, assignment, comments, activity history, and legacy status transitions.
- Contribution totals, recent activity, heatmap, leaderboard, and project analytics. Contribution event writes use unique keys for idempotence.
- Spring JDBC mappings use the source-declared Swing schema as provisional input; no DDL or migration is executed.

## API endpoints

Authentication: `GET /api/auth/csrf`; `POST /api/auth/register`; `POST /api/auth/login`; `POST /api/auth/logout`; `GET /api/auth/me`.

Profiles: `GET|PUT /api/profiles/me`; `GET|PUT /api/profiles/me/skills`; `GET /api/profiles/{username}`.

Projects: `GET|POST /api/projects`; `GET|PUT|DELETE /api/projects/{projectId}`; `GET|POST /api/projects/{projectId}/members`; `DELETE /api/projects/{projectId}/members/{userId}`.

Files: `GET|POST /api/projects/{projectId}/files`; `GET|PUT|DELETE /api/projects/{projectId}/files/{fileId}`; `GET|PUT /api/projects/{projectId}/files/{fileId}/content`.

Issues: `GET /api/issues`; `POST /api/projects/{projectId}/issues`; `GET /api/projects/{projectId}/issues`; `GET|PATCH /api/issues/{issueId}`; `GET|POST /api/issues/{issueId}/comments`; `GET /api/issues/{issueId}/activity`.

Contributions and analytics: `GET /api/contributions/me`; `GET /api/contributions/me/recent`; `GET /api/contributions/me/heatmap`; `GET /api/leaderboard`; `GET /api/analytics/projects/{projectId}`.

`GET /api/analytics/me` from the API plan was optional and is not implemented. See [API_CONTRACT.md](./API_CONTRACT.md) for complete payloads, pagination, authorization, and error formats.

## Project structure

```text
backend/
  pom.xml
  src/main/java/com/devsphere/backend/
    config/       security, CORS, file and storage properties
    controller/   REST route adapters
    domain/       backend enum contract matching legacy enum values
    dto/          validated request/response records and page/error shapes
    entity/       JDBC result records (not JPA entities)
    exception/    API exceptions and centralized error mapping
    repository/   parameterized JDBC queries
    security/     principal, user details, current-user support
    service/      validation, permissions, workflows, scoring, storage
    util/         bounded pagination
  src/test/java/  Mockito/JUnit unit tests
```

## Mock data / frontend state

The backend does not serve mock responses. The Next.js application remains on its separate temporary mock-data layer. Its centralized API client now supports configured backend URL, cookie credentials, and CSRF tokens, but the UI has not been switched from mock operations to live API calls. Authentication, file operations, and writes are real only when a verified database and configured storage are available.

## Persistence status and blockers

- **Live MySQL is not verified.** The inventory phase was blocked by unavailable credentials. The backend has not connected to the database or run database integration tests.
- Table/column definitions are mapped from `src/main/java/com/devsphere/config/DatabaseInitializer.java` only. Existing live tables may be older or different; verify all mappings, profile columns, constraints, cascades, enums, and lengths before use.
- The application requires `DEVSPHERE_DB_USER` and `DEVSPHERE_DB_PASSWORD` for database APIs and reports a clear `503` when absent; it does not mutate schema.
- No migration scripts, database setup scripts, production deployment, or database test fixtures were created.
- Public profile lookup returns `404` for private profiles. The leaderboard only identifies public users or the current viewer.
- The optional `/api/analytics/me` endpoint is not implemented. Skills remain the existing free-form `users.skills` text field.
- Project/file cleanup failures after transaction commit are logged; staged files remain under the configured storage root for operator cleanup.

## Validation results

- `mvn clean test` from `backend/`: **passed**, 8 tests, 0 failures, 0 errors. Tests cover BCrypt compatibility with legacy jBCrypt hashes (including over-72-character passwords), password hashing/validation, login context persistence, issue transition validation, and local file-path safety. They do not require or imply MySQL integration.
- `mvn -DskipTests compile` from `backend/`: **passed** before the final test run; `mvn clean test` also recompiled main and test sources successfully.
- Backend startup without DB credentials: **not verified**. The Java debug tool reported a started session, but the subsequent CSRF endpoint request could not connect; the debug session was no longer active and no backend listener remained. No second launch was attempted. This does not indicate database integration.
- Frontend `npm run lint`: **passed** after the CSRF client change.
- Frontend `npm run build`: **passed** after the CSRF client change; Next.js generated all expected routes.

## Exact backend run commands

From the repository root in PowerShell:

```powershell
Set-Location backend
$env:DEVSPHERE_DB_URL = 'jdbc:mysql://localhost:3306/devsphere_v2?useSSL=true&serverTimezone=UTC'
$env:DEVSPHERE_DB_USER = '<database-user>'
$env:DEVSPHERE_DB_PASSWORD = '<database-password>'
$env:DEVSPHERE_STORAGE_DIR = 'devsphere-storage'
$env:DEVSPHERE_MAX_FILE_SIZE_MB = '25'
$env:DEVSPHERE_COOKIE_SECURE = 'false'
mvn spring-boot:run
```

Use the correct verified database URL and credentials only after live schema review. V2 targets the dedicated `devsphere_v2` database; the V1 `devsphere` database must not be used or overwritten. Additional settings and usage notes are in [backend/README.md](../backend/README.md).
