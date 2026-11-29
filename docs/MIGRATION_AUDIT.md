# DevSphere 2.0 — Phase 1 Migration Audit

**Audit scope:** repository source and documentation, read-only  
**Audit date:** 2026-11-23  
**Status:** implementation and migration analysis only; no source or database changes

## Evidence and limits

This audit inspected the checked-in Java, Maven configuration, schema initializer, DAO/service/UI code, and existing documentation. Findings marked **Verified** are supported by that repository evidence. Findings marked **Proposed** describe the target web application, not current functionality.

The schema below is the schema declared by `DatabaseInitializer`, not a live `SHOW CREATE TABLE` result. No SQL dump or database export is checked into this repository, and the `DEVSPHERE_DB_*` environment variables are unset in this environment. Therefore, live table definitions, installed indexes/constraints, row counts, existing records, and data quality could not be inspected. No connection or database query was attempted. Do not treat the initializer as proof that a deployed database has exactly these definitions.

No credentials are reproduced in this audit.

## Current application architecture

**Verified:** DevSphere is a Java 21 desktop application built by Maven. The application starts on the Swing event-dispatch thread, calls the additive database initializer, then opens the Swing authentication frame. Services coordinate validation and business rules, DAOs issue JDBC prepared statements, domain data is represented by Java records, and project-file contents are kept on the local filesystem. There is no HTTP server, browser client, Spring application, REST API, or persistent authentication-session table in the current code.

| Area | Verified implementation |
|---|---|
| UI | `com.devsphere.ui`: Swing frames, panels, forms, dialogs, tables and navigation. |
| Business logic | `com.devsphere.service`: authentication, profile validation/completion, project and issue permissions, file rules, contribution events and reporting. |
| Persistence | `com.devsphere.dao`: JDBC DAOs using prepared statements and explicit SQL. |
| Schema setup | `com.devsphere.config.DatabaseInitializer`: `CREATE TABLE IF NOT EXISTS` plus selected conditional `ALTER TABLE ADD COLUMN` statements. No versioned migration ledger is present. |
| Models | `com.devsphere.model`: records/enums for users, projects, memberships, files, issues, comments, activities, and contribution reports. |
| Database connection | Environment-based JDBC URL/user/password; default URL targets local `devsphere`. |
| File storage | Local directory configured by `DEVSPHERE_STORAGE_DIR`, default `devsphere-storage`; metadata is in MySQL. |
| Build/dependencies | Maven, Java release 21, MySQL Connector/J 9.1.0, jbcrypt 0.4, and JUnit Jupiter. No Spring or frontend dependencies are present. |

## Verified features and behavior

- **Authentication:** registration validates required fields, email syntax, and password confirmation; the service hashes passwords with jBCrypt `BCrypt.hashpw` and `gensalt(12)`. Login looks up username or email and verifies with `BCrypt.checkpw`. The user table stores the encoded hash in `password_hash VARCHAR(60)`. The returned desktop `Session` is an in-memory user-data record, not a server-managed web session.
- **Developer profiles:** editable full name, headline, biography, comma-separated/free-form skills, GitHub/LinkedIn/portfolio URLs and `PUBLIC`/`PRIVATE` visibility. Username and email are displayed read-only in the profile UI. URL checks require HTTP(S). A profile-completion percentage and self-preview exist; the code does not provide a public profile-directory query/API.
- **Projects:** project creation/editing, statuses, category, technologies, GitHub URL, owner, member listing and project deletion. New project and owner membership are created in a JDBC transaction. Project access is based on membership; only the owner can edit/delete the project or add/remove members.
- **Membership:** roles are only `OWNER` and `MEMBER`. The project owner is inserted as an owner member. A unique project/user pair prevents duplicate membership. The owner cannot be removed; a regular member cannot manage membership.
- **Project files:** upload, download, replace, metadata rename/description and delete. Any project member can list/upload/download; only the project owner or the file uploader can replace, edit metadata or delete. Files are limited to the configured size (default 25 MiB; invalid setting falls back to 25 MiB) and an extension allowlist. Filenames are checked, stored files use UUID names, and normalized paths are constrained under the storage root.
- **Issues:** members can list/create/read/update issues and see comments/activity. Supported types are bug/task/feature; priorities are low/medium/high/critical; statuses are open/in progress/resolved/closed. Assignees must be project members. The service validates status transitions and records priority, status, assignee, creation and comment events in `issue_activity`. There is no issue deletion or comment edit/delete operation in the current services.
- **Comments:** project members can list and add non-empty comments (up to 4,000 characters); adding a comment also creates issue activity and contribution activity.
- **Contribution scoring:** recorded events have fixed point values in code: project created 15, issue created 5, issue resolved 15, issue closed 5, comment added 2, project completed 20, and issue status changed 2. A unique event key plus `INSERT IGNORE` makes an identical key idempotent. Summary points are sums of recorded rows; activity count is row count. The UI explicitly describes these as recorded points, not verified productivity.
- **Contribution views:** recent activity (20 rows), date-range daily heatmap, global and project-filtered leaderboard, and per-project counts of recorded activities, contributors, created/resolved issues and most-active member. The heatmap counts contribution activity rows per date. Project analytics is queried for the signed-in user's projects in the current UI.
- **Leaderboard scope detail:** the current DAO left-joins contribution rows from `users`; a project filter limits matched contribution rows but does not restrict ranked users to project members. Global results likewise include every user, including profiles marked private.
- **Other activity history:** `issue_activity` records issue changes/comments, but these rows are not themselves used as contribution points; `contribution_activities` is the scoring ledger.

## Declared database schema

The initializer declares **eight tables**. `InnoDB` and `utf8mb4_unicode_ci` are specified when tables are first created. It does not declare explicit `CHECK` constraints. MySQL `ENUM`, `NOT NULL`, primary/unique keys and foreign keys provide the constraints listed below.

| Table | Primary key, important columns and constraints |
|---|---|
| `users` | `id BIGINT AUTO_INCREMENT`; `full_name`, `username`, `email`, `password_hash` required; `username` and `email` each unique; nullable `skills`, headline, biography and social links; profile visibility enum defaults to `PRIVATE`; `created_at` defaults to current timestamp. No user-role, session or normalized skill table is declared. |
| `projects` | `id BIGINT AUTO_INCREMENT`; required name/owner; nullable description, category, technologies and GitHub URL; status enum `PLANNING`, `ACTIVE`, `COMPLETED`, `ON_HOLD`; created/updated timestamps. `owner_id → users.id` (no delete cascade). Indexes: `owner_id`, `status`. |
| `project_members` | `id BIGINT AUTO_INCREMENT`; required project/user; role enum `OWNER`/`MEMBER`, default `MEMBER`; `joined_at`; unique `(project_id,user_id)`. `project_id → projects.id ON DELETE CASCADE`; `user_id → users.id` (no cascade). Indexes: `user_id`, `project_id`. |
| `project_files` | `id BIGINT AUTO_INCREMENT`; required project, original/stored names, relative path, byte size and uploader; nullable extension/description; upload/update timestamps. `stored_name` is globally unique. `project_id → projects.id ON DELETE CASCADE`; `uploaded_by → users.id` (no cascade). Indexes: project and uploader. |
| `issues` | `id BIGINT AUTO_INCREMENT`; required project, title, type, priority, status and reporter; nullable description, assignee and due date; created/updated timestamps. Enums: type `BUG`/`TASK`/`FEATURE`; priority `LOW`/`MEDIUM`/`HIGH`/`CRITICAL`; status `OPEN`/`IN_PROGRESS`/`RESOLVED`/`CLOSED`. Project FK cascades; reporter and assignee FKs do not. Indexes: project, status, priority, assignee. |
| `issue_comments` | `id BIGINT AUTO_INCREMENT`; required issue, user, comment and creation timestamp. Issue FK cascades; user FK does not. Index: `issue_id`. |
| `issue_activity` | `id BIGINT AUTO_INCREMENT`; required issue, actor, action type and creation timestamp; nullable old/new values. Issue FK cascades; user FK does not. Indexes: issue and creation time. |
| `contribution_activities` | `id BIGINT AUTO_INCREMENT`; required user, type, points, unique event key and timestamp; nullable project/issue. User FK does not cascade; project and issue FKs cascade. Indexes: `(user_id,created_at)`, `(project_id,created_at)`, and `created_at`. Project deletion code first detaches project/issue IDs from contribution rows in a transaction to retain historical rows. |

Foreign-key relationships: users own projects, join projects through `project_members`, upload project files, report/receive issues, author issue comments/activity, and own contribution rows. Projects have members, files, issues and contribution rows. Issues have comments, issue-history rows and optional contribution references. There is no declared direct FK from membership to project owner beyond the project and user relations; ownership is also stored in `projects.owner_id`.

### Compatibility and live data status

- **Verified source definition:** the initializer creates missing tables and conditionally adds the profile fields to `users` and category/technologies/GitHub fields to `projects`. It does not drop tables or reset records. It does not inspect/repair all existing column definitions, indexes, or constraints when a table already exists.
- **Not verified:** actual deployed schema version, contents, row counts, enum/type drift, orphan records, index/constraint drift, and storage-directory completeness. These need a separately authorized, read-only pre-migration inventory against the intended database and filesystem.
- There is no checked-in SQL dump or migration history. Treat the declared schema as a useful starting point, not a complete migration source of truth.
- Skills are currently free-form text, not relationally normalized. Contributions are event rows, not a separately persisted aggregate. Sessions are not persisted in MySQL.

## Reuse versus rebuild

| Classification | Audit result |
|---|---|
| Reusable business rules (after extraction and testing) | Registration validation and BCrypt verification; profile URL/visibility/completion rules; project owner/member authorization; file validation and owner/uploader rules; issue validation and status transitions; contribution event types/point policy and date-range queries. These are plain Java services/rules, but their current constructors and DAO calls are not Spring-managed. |
| Reusable persistence knowledge | Table/column names, constraints, enum values, query intent and transaction boundaries. SQL can guide Spring JDBC repositories. Do not blindly transplant the initializer or assume database state equals it. |
| Adapt rather than copy | Java records/domain enums, DAO SQL, configuration and file service. Introduce API DTOs (never expose `password_hash` or local paths); add Spring-managed transactions, authentication context and HTTP error mapping. |
| Replace | All Swing frames/panels/dialogs, Swing event handlers, `JOptionPane` flows, file chooser interactions and `SwingWorker` UI behavior. Replace with Next.js routes/pages, React components/forms and browser upload/download flows. |
| New implementation | Spring Boot application startup, REST controllers, Spring Security filter/session configuration, request/response validation and API error contract; Next.js/Tailwind frontend; deployment/runtime configuration, CORS/CSRF policy where applicable, database migration process and web integration tests. |
| Not currently implemented as a server feature | Browser-accessible sessions, public profile lookup, comment edit/delete, issue delete, role/permission customization beyond owner/member, or persistent authentication/session revocation. These require explicit product decisions before adding. |

## Security and migration risks

1. **BCrypt continuity:** preserve existing 60-character hashes and verify representative legacy hashes with the selected Spring Security `BCryptPasswordEncoder` configuration (strength 12 is the current generation cost). Do not bulk re-hash without the plaintext password. Do not expose hashes in API DTOs/logs. Verify compatibility before switching login traffic.
2. **Session model:** the current in-memory desktop session does not migrate to a web session automatically. Add server-side authentication and logout/revocation behavior. For cookie sessions, use secure, HttpOnly, SameSite cookies and CSRF protection for state-changing requests; define CORS only if frontend/backend origins differ.
3. **Existing data:** actual data could not be inspected in this pass. Before migration, take a verified backup and inventory live schema/row counts, uniqueness collisions, orphans, nulls and enum values; verify recovery before any schema/data change.
4. **Schema drift:** `CREATE TABLE IF NOT EXISTS` does not reconcile all definitions on deployed tables. A Spring/Flyway rollout must baseline the actual schema and use reviewed, versioned, additive migrations; disable automatic destructive DDL.
5. **Skills representation:** current `skills TEXT` content may be inconsistent free text, including comma delimiters. Preserve the raw representation during initial cutover; define normalization/mapping only after examining real values and deciding whether skill names/proficiency are needed.
6. **File durability and paths:** database metadata is separate from local file bytes. Record the current root and project directory layout, inventory files/metadata, and test restore/mapping before cutover. A different host/container will not see local files by default. Keep access checks and size/extension/path validation server-side; never expose stored paths.
7. **Delete/cascade semantics:** project deletion cascades membership, files, issues, comments and issue activity; existing project-delete logic explicitly detaches contributions to preserve them. Reproduce this intentionally and transactionally. User foreign keys are restrictive (no cascade); project deletion has wider effects than a UI-only operation suggests.
8. **Permissions and privacy:** enforce owner/member/file-uploader/assignee checks on every HTTP request, not in React alone. Global leaderboard currently includes all users regardless of profile visibility; decide whether that is intended for the web product and avoid treating the existing `PUBLIC` profile flag as authorization for unrelated data.
9. **Score consistency:** preserve point values, event-key semantics, event timestamps and uniqueness to avoid duplicate/missing points during cutover. Existing keys such as a status key tied to issue/status make repeat transitions to the same status idempotent; avoid inventing a rebuild rule that changes recorded totals. Clarify score policy changes separately.
10. **Swing coupling:** the current entry point invokes database initialization at launch and the UI/service composition manually creates DAOs/services. Do not launch the desktop app as a web migration step; avoid sharing its startup initializer with production web startup.

## Phase 1 conclusion

DevSphere already has a usable relational domain and meaningful Java business rules, but it is a desktop/JDBC application rather than a web system. The highest-value reuse is validated business behavior and the documented MySQL model. The UI, login/session boundary, persistence integration and delivery architecture need web-oriented implementation. Actual installed database state and real data remain unverified pending approved read-only access.
