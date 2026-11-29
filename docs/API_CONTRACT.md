# DevSphere Backend API Contract

This contract describes the Spring Boot backend in `backend/`. It is a provisional contract for the Next.js frontend and is not evidence that the MySQL schema is available or verified. All endpoints use the `/api` prefix and JSON unless noted otherwise.

## Conventions

- Authenticated requests use the server-side `JSESSIONID` cookie. Login credentials are sent once to the login endpoint; the backend establishes the session.
- Before a `POST`, `PUT`, `PATCH`, or `DELETE`, call `GET /api/auth/csrf`, retain its `XSRF-TOKEN` cookie, and send the returned `csrfToken` value in the `X-XSRF-TOKEN` header. The frontend helper does this automatically.
- List responses use `{ "content": [], "page": 0, "size": 20, "totalElements": 0, "totalPages": 0 }`. `page` is zero-based; `size` is 1–100.
- Errors use `{ "timestamp", "status", "error", "message", "path", "fieldErrors" }`. Validation failures return field-specific messages.
- Enum strings are uppercase. Dates use ISO-8601 (`YYYY-MM-DD`); timestamps use local date-time JSON values from the provisional schema.
- Data requests return `503 Service Unavailable` when `DEVSPHERE_DB_USER` or `DEVSPHERE_DB_PASSWORD` is missing, or the database cannot be reached.

## Authentication

| Method and path | Request | Response / behavior |
|---|---|---|
| `GET /api/auth/csrf` | None | `{ "csrfToken": "..." }`; sets/refreshes the CSRF cookie. |
| `POST /api/auth/register` | `{ "fullName", "username", "email", "password", "confirmPassword", "skills" }` | `201`; safe user summary `{ "id", "fullName", "username", "email", "skills" }`. Passwords must match; username is 3–30 alphanumeric/underscore characters; new BCrypt passwords are limited to 72 UTF-8 bytes. |
| `POST /api/auth/login` | `{ "usernameOrEmail", "password" }` | `200`; safe user summary and session cookie. |
| `POST /api/auth/logout` | No body | `204`; invalidates the session. Requires CSRF token. |
| `GET /api/auth/me` | None | Authenticated safe user summary. |

BCrypt is used for new passwords. The backend uses Spring's BCrypt encoder at cost 12; a test verifies compatibility with the legacy jBCrypt `$2a$` format. Hashes are never serialized.

## Profiles

| Method and path | Request | Response / behavior |
|---|---|---|
| `GET /api/profiles/me` | None | Authenticated editable profile plus `completionPercentage`, `completedFields`, and `missingFields`. |
| `PUT /api/profiles/me` | `{ "fullName", "professionalHeadline", "biography", "skills", "githubUrl", "linkedinUrl", "portfolioUrl", "visibility" }` | Updated profile. Social URLs must be HTTP(S). |
| `GET /api/profiles/me/skills` | None | `{ "skills": "..." }`. |
| `PUT /api/profiles/me/skills` | `{ "skills": "..." }` | Updated profile. Skills remain the legacy free-form text field, not a normalized catalog. |
| `GET /api/profiles/{username}` | None | Public-profile fields only. Private profiles return `404`. |

`visibility` is `PUBLIC` or `PRIVATE`. Private users are not included by name in the leaderboard except for the authenticated viewer.

## Projects and membership

| Method and path | Request | Authorization / response |
|---|---|---|
| `GET /api/projects?page=0&size=20` | None | Caller-visible member projects, paginated. |
| `POST /api/projects` | `{ "name", "description", "category", "technologies", "githubUrl", "status" }` | Authenticated; `201`; owner membership is created in the same transaction. |
| `GET /api/projects/{projectId}` | None | Project member. |
| `PUT /api/projects/{projectId}` | Same fields as create | Project owner. |
| `DELETE /api/projects/{projectId}` | None | Project owner; detaches retained contribution history and deletes the project. Storage cleanup runs after commit. |
| `GET /api/projects/{projectId}/members` | None | Project member. |
| `POST /api/projects/{projectId}/members` | `{ "usernameOrEmail" }` | Owner adds an existing user as `MEMBER`; `201`. |
| `DELETE /api/projects/{projectId}/members/{userId}` | None | Owner removes a non-owner member; `204`. |

Project statuses are `PLANNING`, `ACTIVE`, `COMPLETED`, and `ON_HOLD`. Membership roles are `OWNER` and `MEMBER`; only owners may edit/delete projects or manage membership.

## Project files

All file routes require project membership. The owner or the file uploader may change or delete a file.

| Method and path | Request | Response / behavior |
|---|---|---|
| `GET /api/projects/{projectId}/files?page=0&size=20` | None | Paginated metadata; never exposes server storage paths. |
| `POST /api/projects/{projectId}/files` | `multipart/form-data`: `file` and optional `description` | `201`; generated storage filename and safe metadata response. |
| `GET /api/projects/{projectId}/files/{fileId}` | None | File metadata. |
| `GET /api/projects/{projectId}/files/{fileId}/content` | None | Attachment download with a UTF-8 content-disposition filename. |
| `PUT /api/projects/{projectId}/files/{fileId}` | `{ "originalName", "description" }` | Metadata update; does not replace bytes. |
| `PUT /api/projects/{projectId}/files/{fileId}/content` | `multipart/form-data`: `file` | Replaces bytes while retaining the metadata row. |
| `DELETE /api/projects/{projectId}/files/{fileId}` | None | `204`; file removal is staged with the database transaction. |

The upload allowlist mirrors the Swing service: PDF, common image/document/archive formats, text/data formats, Java, XML, JSON, SQL, YAML, and properties files. The default limit is 25 MiB, configurable up to 1024 MiB. Names are reduced to a basename; disk names are generated UUIDs. Paths are normalized under `DEVSPHERE_STORAGE_DIR`, and symlink traversal is rejected.

## Issues, comments, and history

| Method and path | Request | Authorization / response |
|---|---|---|
| `GET /api/issues?search=&status=&priority=&type=&assigneeId=&page=0&size=20` | None | Paginated issues within the caller's project memberships. |
| `POST /api/projects/{projectId}/issues` | `{ "title", "description", "issueType", "priority", "status", "assigneeId", "dueDate" }` | Member creates; reporter is always the caller; `201`. |
| `GET /api/projects/{projectId}/issues?page=0&size=20` | None | Paginated project issues; caller must be a member. |
| `GET /api/issues/{issueId}` | None | Issue details; caller must be a project member. |
| `PATCH /api/issues/{issueId}` | Any of `title`, `description`, `issueType`, `priority`, `status`, `assigneeId`, `dueDate`; use `clearDescription`, `clearAssignee`, or `clearDueDate: true` to clear nullable fields. | Member; updates and records activity/contribution effects. |
| `GET /api/issues/{issueId}/comments` | None | Project member. |
| `POST /api/issues/{issueId}/comments` | `{ "comment" }` | Nonblank, at most 4000 characters; member; `201`. |
| `GET /api/issues/{issueId}/activity` | None | Project member. |

Issue types are `BUG`, `TASK`, and `FEATURE`; priorities are `LOW`, `MEDIUM`, `HIGH`, and `CRITICAL`; statuses are `OPEN`, `IN_PROGRESS`, `RESOLVED`, and `CLOSED`. Assignment must target a project member. Transitions follow the Swing rules: `OPEN → IN_PROGRESS → RESOLVED → CLOSED`; `RESOLVED` and `CLOSED` may reopen to `OPEN`.

## Contribution intelligence

| Method and path | Response / behavior |
|---|---|
| `GET /api/contributions/me` | Total points, event count, and point totals grouped by activity type. |
| `GET /api/contributions/me/recent` | Up to 20 caller contribution events. |
| `GET /api/contributions/me/heatmap?from=YYYY-MM-DD&to=YYYY-MM-DD` | Daily counts, points, and activity types; `from` is inclusive, `to` is exclusive, and the range is at most 366 days. |
| `GET /api/leaderboard?projectId={id}&page=0&size=20` | Paginated global or project ranking. Project scope requires membership; private names remain hidden except for the caller. |
| `GET /api/analytics/projects/{projectId}` | Activity count, contributor count, issues created/resolved, and most active member; project member only. |

Contribution events are recorded internally by project, issue, status, and comment operations. Clients cannot submit arbitrary user IDs or points. Point values follow the Swing contribution DAO: project created 15, issue created 5, status changed 2, issue resolved 15, issue closed 5, comment added 2, and project completed 20. Event keys are unique and writes are idempotent.

The optional `/api/analytics/me` convenience endpoint in `API_PLAN.md` is not implemented; the frontend can compose the supported contribution and project endpoints.

## Provisional persistence and known limits

Persistence currently uses parameterized Spring JDBC repositories, not JPA. Table/column mappings are derived from the declarations in `src/main/java/com/devsphere/config/DatabaseInitializer.java`; those declarations are not confirmed against the live MySQL instance. The backend does not create, alter, migrate, or reset tables. Confirm the live schema, foreign keys/cascades, enum values, collation, and column lengths before using these endpoints against real data.
