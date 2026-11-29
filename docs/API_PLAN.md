# DevSphere 2.0 — Proposed REST API Plan

**Status:** proposed contract for Phase 2; no REST API currently exists.

Base path: `/api`. JSON request/response bodies unless a route says multipart or binary. IDs are decimal identifiers corresponding to current `BIGINT` keys. All routes below are recommendations, not verified current endpoints.

## Authorization terms

- **Public:** no authenticated session; only explicitly approved public profile data.
- **Authenticated:** valid web session.
- **Self:** authenticated user may access their own resource only.
- **Member:** authenticated project member, including owner.
- **Owner:** project owner only.
- **Owner/uploader:** project owner or the uploader of that file.

Backend authorization is mandatory for each request; frontend route guards do not grant access. Project access failures should not reveal whether a private resource exists where that distinction would leak information.

## Authentication

| Method | URL | Purpose | Authorization |
|---|---|---|---|
| `POST` | `/api/auth/register` | Register with full name, username, email, password, confirmation and optional skills. Preserve current validation and BCrypt compatibility. | Public |
| `POST` | `/api/auth/login` | Authenticate by username or email and establish the configured web session. | Public |
| `POST` | `/api/auth/logout` | Invalidate the current session and clear its cookie. | Authenticated |
| `GET` | `/api/auth/me` | Return the authenticated user's safe identity/profile summary. | Authenticated |

Passwords and password hashes must never appear in response bodies or logs. Cookie-session mutations require the approved CSRF strategy.

## Developer profiles

| Method | URL | Purpose | Authorization |
|---|---|---|---|
| `GET` | `/api/profiles/me` | Read the caller's full editable profile and completion status. | Self |
| `PUT` | `/api/profiles/me` | Update name, headline, biography, skills, social URLs and visibility. | Self |
| `GET` | `/api/profiles/{username}` | Read a public profile, omitting private fields as product policy defines. New lookup capability. | Public only when profile visibility is `PUBLIC`; otherwise deny/not-found |
| `GET` | `/api/profiles/me/skills` | Read the caller's existing free-form skill value as a skills representation. | Self |
| `PUT` | `/api/profiles/me/skills` | Replace skills. Initially map to the existing `users.skills` text field; do not imply a normalized skill catalog. | Self |

Public profile lookup is not implemented in the desktop app. Confirm which fields are public and whether private profiles are hidden before exposing this route.

## Projects and members

| Method | URL | Purpose | Authorization |
|---|---|---|---|
| `GET` | `/api/projects` | List projects where the caller is a member. | Authenticated; results scoped to caller |
| `POST` | `/api/projects` | Create project and owner membership atomically. | Authenticated |
| `GET` | `/api/projects/{projectId}` | Read project details. | Member |
| `PUT` | `/api/projects/{projectId}` | Update name, description, category, technologies, GitHub URL or status. | Owner |
| `DELETE` | `/api/projects/{projectId}` | Delete project and apply the existing cascade/contribution-retention behavior transactionally. | Owner |
| `GET` | `/api/projects/{projectId}/members` | List project members and roles. | Member |
| `POST` | `/api/projects/{projectId}/members` | Add an existing user by username/email as `MEMBER`. | Owner |
| `DELETE` | `/api/projects/{projectId}/members/{userId}` | Remove a non-owner member. | Owner; owner cannot be removed through this route |

Only the existing `OWNER` and `MEMBER` roles are in scope. Do not infer roles such as admin, maintainer or guest.

## Project files

| Method | URL | Purpose | Authorization |
|---|---|---|---|
| `GET` | `/api/projects/{projectId}/files` | List file metadata. | Member |
| `POST` | `/api/projects/{projectId}/files` | Upload one file as `multipart/form-data`, with optional description. | Member |
| `GET` | `/api/projects/{projectId}/files/{fileId}` | Read file metadata. | Member |
| `GET` | `/api/projects/{projectId}/files/{fileId}/content` | Download bytes with a safe content-disposition filename. | Member |
| `PUT` | `/api/projects/{projectId}/files/{fileId}` | Rename/describe metadata without replacing content. | Owner/uploader |
| `PUT` | `/api/projects/{projectId}/files/{fileId}/content` | Replace file content while preserving the metadata record. | Owner/uploader |
| `DELETE` | `/api/projects/{projectId}/files/{fileId}` | Delete metadata and stored content with explicit failure reporting. | Owner/uploader |

Enforce configured maximum size, extension policy, generated storage names and path containment on the server. Do not return `relative_path` or `stored_name` to clients.

## Issues, comments and activity

| Method | URL | Purpose | Authorization |
|---|---|---|---|
| `GET` | `/api/issues` | List caller-visible issues; support current filters: search, status, priority, type and assignee. | Authenticated; results restricted to caller's project memberships |
| `POST` | `/api/projects/{projectId}/issues` | Create an issue with current type/priority/status/due-date fields; caller is reporter. | Member |
| `GET` | `/api/projects/{projectId}/issues` | List issues in a project. | Member |
| `GET` | `/api/issues/{issueId}` | Read issue details. | Member of its project |
| `PATCH` | `/api/issues/{issueId}` | Update issue fields, validate status transitions and member-only assignment, and record history/contribution effects. | Member of its project |
| `GET` | `/api/issues/{issueId}/comments` | List issue comments. | Member of its project |
| `POST` | `/api/issues/{issueId}/comments` | Add a comment and corresponding issue-history/contribution events. | Member of its project |
| `GET` | `/api/issues/{issueId}/activity` | Read issue change/comment history. | Member of its project |

Issue delete and comment edit/delete endpoints are intentionally omitted: those operations are not present in the current services and require an explicit product decision.

## Contributions, heatmap, leaderboard and analytics

| Method | URL | Purpose | Authorization |
|---|---|---|---|
| `GET` | `/api/contributions/me` | Read caller's total points, activity count and per-type point breakdown. | Self |
| `GET` | `/api/contributions/me/recent` | Read caller's recent contribution events (currently up to 20). | Self |
| `GET` | `/api/contributions/me/heatmap?from={date}&to={date}` | Read daily activity counts, points and activity types. Use `from` inclusive and `to` exclusive, matching current SQL. | Self |
| `GET` | `/api/leaderboard?projectId={id}` | Read global or project-scoped ranking, with score/activity count. | Authenticated; project-scoped request requires Member |
| `GET` | `/api/analytics/projects/{projectId}` | Read activity/contributor/issue-created/issue-resolved/most-active-member statistics. | Member |
| `GET` | `/api/analytics/me` | Optional dashboard summary combining self contribution metrics and caller-visible project analytics. Proposed convenience aggregation. | Self |

The current global leaderboard returns names/usernames for every user regardless of profile visibility. Its project-filtered query also includes every user, even those with no contribution in that project, because it left-joins all users and filters contribution rows. Before shipping the web version, explicitly decide whether authenticated users may see this data, whether project rankings should be limited to members/contributors, and how `PRIVATE` profile visibility affects ranking output. Project analytics must enforce membership at the API/service layer; the existing DAO itself takes only a project ID.

## Contract-wide requirements

- Validate IDs, enums, dates, query limits and body sizes; reject invalid requests with consistent 4xx responses.
- Use status codes consistently (`201` for created resources, `204` for successful no-content deletion, `401` unauthenticated, `403` forbidden, `404` not found/hidden, `409` uniqueness conflicts, `422` or `400` validation per the chosen standard).
- Avoid returning `password_hash`, raw session data, local storage paths or server filesystem details.
- Treat contribution writes as idempotent according to existing event keys; use transactions so business changes and their history/scoring writes stay consistent.
- Document pagination for potentially large project, issue, member, file and leaderboard lists before production; current desktop queries often load complete lists.
