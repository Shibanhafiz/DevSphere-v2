# DevSphere 2.0 — Phase 2 Live Database Inventory

**Inspection date:** 2026-11-23 (rechecked after the Phase 2 revisit request)  
**Mode:** read-only  
**Result:** live MySQL inventory **not performed** — required connection configuration is unavailable.

## Reinspection update

The database environment was rechecked after the user indicated it had been configured. `DEVSPHERE_DB_USER` and `DEVSPHERE_DB_PASSWORD` are unset in the process, user, and machine environment scopes visible to this workspace. `DEVSPHERE_DB_URL` and `DEVSPHERE_STORAGE_DIR` are also unset; no `.env` file is present, and the application does not load one automatically.

The repository's `DatabaseTest` was run. It failed before opening a database connection, reporting the exact safe error:

```text
Database configuration error: Missing required environment variable: DEVSPHERE_DB_USER
SQL state: 08001, error code: 0
```

`DatabaseTest` executes only `SELECT DATABASE()` after obtaining a connection. Because connection setup failed, that query did not execute. No live metadata, table, column, index, constraint, or row query was run.

## Connection verification

| Item | Result |
|---|---|
| `DEVSPHERE_DB_USER` | **Missing** in process, user, and machine environment scopes visible to this workspace. |
| `DEVSPHERE_DB_PASSWORD` | **Missing** in process, user, and machine environment scopes visible to this workspace. No password value was requested, displayed, or written. |
| `DEVSPHERE_DB_URL` | Unset in visible environment scopes. This setting is optional in the application; its code default is `jdbc:mysql://localhost:3306/devsphere`. |
| Connection attempt | Repository connection test attempted; failed before connection creation with SQLState `08001`, error code `0`, exact error `Missing required environment variable: DEVSPHERE_DB_USER`. No SQL statement executed. |
| Database/server identity | Not verified. MySQL 8.4 is the project target, not a live-server observation. |

The exact missing configuration is `DEVSPHERE_DB_USER` and `DEVSPHERE_DB_PASSWORD`. They were not visible to the application process used for the test. Provide them to the VS Code/application process through the approved secret/environment mechanism, then rerun the live read-only inventory. Do not send credentials in chat or commit them to files.

## Actual tables and schema

**Live table names: unknown / not inspected.** No database connection was available, so this report cannot assert which tables exist in the configured database. The following are the eight tables declared in `DatabaseInitializer`, also summarized in the Phase 1 audit; they are **expected/source-declared definitions, not verified live definitions**.

### Source-declared columns

Types, nullability and defaults below reflect the initializer's `CREATE TABLE` statements. A conditional column addition is also declared for selected older `users` and `projects` tables. Actual live column definitions and table drift remain unverified.

| Table | Columns declared by the application |
|---|---|
| `users` | `id BIGINT AUTO_INCREMENT PRIMARY KEY`; `full_name VARCHAR(150) NOT NULL`; `username VARCHAR(50) NOT NULL UNIQUE`; `email VARCHAR(254) NOT NULL UNIQUE`; `password_hash VARCHAR(60) NOT NULL`; `skills TEXT NULL`; `professional_headline VARCHAR(180) NULL`; `biography TEXT NULL`; `github_url VARCHAR(500) NULL`; `linkedin_url VARCHAR(500) NULL`; `portfolio_url VARCHAR(500) NULL`; `profile_visibility ENUM('PUBLIC','PRIVATE') NOT NULL DEFAULT 'PRIVATE'`; `created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP`. |
| `projects` | `id BIGINT AUTO_INCREMENT PRIMARY KEY`; `name VARCHAR(150) NOT NULL`; `description TEXT NULL`; `category VARCHAR(100) NULL`; `technologies TEXT NULL`; `github_url VARCHAR(500) NULL`; `owner_id BIGINT NOT NULL`; `status ENUM('PLANNING','ACTIVE','COMPLETED','ON_HOLD') NOT NULL DEFAULT 'PLANNING'`; `created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP`; `updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP`. |
| `project_members` | `id BIGINT AUTO_INCREMENT PRIMARY KEY`; `project_id BIGINT NOT NULL`; `user_id BIGINT NOT NULL`; `role ENUM('OWNER','MEMBER') NOT NULL DEFAULT 'MEMBER'`; `joined_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP`. |
| `project_files` | `id BIGINT AUTO_INCREMENT PRIMARY KEY`; `project_id BIGINT NOT NULL`; `original_name VARCHAR(255) NOT NULL`; `stored_name VARCHAR(255) NOT NULL UNIQUE`; `relative_path VARCHAR(700) NOT NULL`; `file_size BIGINT NOT NULL`; `file_extension VARCHAR(20) NULL`; `description VARCHAR(1000) NULL`; `uploaded_by BIGINT NOT NULL`; `uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP`; `updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP`. |
| `issues` | `id BIGINT AUTO_INCREMENT PRIMARY KEY`; `project_id BIGINT NOT NULL`; `title VARCHAR(200) NOT NULL`; `description TEXT NULL`; `issue_type ENUM('BUG','TASK','FEATURE') NOT NULL`; `priority ENUM('LOW','MEDIUM','HIGH','CRITICAL') NOT NULL DEFAULT 'MEDIUM'`; `status ENUM('OPEN','IN_PROGRESS','RESOLVED','CLOSED') NOT NULL DEFAULT 'OPEN'`; `reporter_id BIGINT NOT NULL`; `assignee_id BIGINT NULL`; `due_date DATE NULL`; `created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP`; `updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP`. |
| `issue_comments` | `id BIGINT AUTO_INCREMENT PRIMARY KEY`; `issue_id BIGINT NOT NULL`; `user_id BIGINT NOT NULL`; `comment TEXT NOT NULL`; `created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP`. |
| `issue_activity` | `id BIGINT AUTO_INCREMENT PRIMARY KEY`; `issue_id BIGINT NOT NULL`; `user_id BIGINT NOT NULL`; `action_type VARCHAR(50) NOT NULL`; `old_value VARCHAR(500) NULL`; `new_value VARCHAR(500) NULL`; `created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP`. |
| `contribution_activities` | `id BIGINT AUTO_INCREMENT PRIMARY KEY`; `user_id BIGINT NOT NULL`; `project_id BIGINT NULL`; `issue_id BIGINT NULL`; `activity_type VARCHAR(50) NOT NULL`; `points INT NOT NULL`; `event_key VARCHAR(180) NOT NULL UNIQUE`; `created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP`. |

### Source-declared keys, relationships and indexes

These are **not live-verified**. No actual primary keys, foreign keys, indexes or constraints were queried.

| Table | Declared relationships / uniqueness | Declared non-unique indexes |
|---|---|---|
| `users` | Primary key `id`; unique `username`; unique `email`. | None explicitly declared. |
| `projects` | Primary key `id`; `fk_projects_owner`: `owner_id → users.id`. | `idx_projects_owner(owner_id)`; `idx_projects_status(status)`. |
| `project_members` | Primary key `id`; unique `uq_project_member(project_id,user_id)`; `fk_project_members_project`: `project_id → projects.id ON DELETE CASCADE`; `fk_project_members_user`: `user_id → users.id`. | `idx_project_members_user(user_id)`; `idx_project_members_project(project_id)`. |
| `project_files` | Primary key `id`; unique `stored_name`; `fk_project_files_project`: `project_id → projects.id ON DELETE CASCADE`; `fk_project_files_user`: `uploaded_by → users.id`. | `idx_project_files_project(project_id)`; `idx_project_files_uploader(uploaded_by)`. |
| `issues` | Primary key `id`; `fk_issues_project`: `project_id → projects.id ON DELETE CASCADE`; `fk_issues_reporter`: `reporter_id → users.id`; `fk_issues_assignee`: `assignee_id → users.id`. | `idx_issues_project(project_id)`; `idx_issues_status(status)`; `idx_issues_priority(priority)`; `idx_issues_assignee(assignee_id)`. |
| `issue_comments` | Primary key `id`; `fk_issue_comments_issue`: `issue_id → issues.id ON DELETE CASCADE`; `fk_issue_comments_user`: `user_id → users.id`. | `idx_issue_comments_issue(issue_id)`. |
| `issue_activity` | Primary key `id`; `fk_issue_activity_issue`: `issue_id → issues.id ON DELETE CASCADE`; `fk_issue_activity_user`: `user_id → users.id`. | `idx_issue_activity_issue(issue_id)`; `idx_issue_activity_created(created_at)`. |
| `contribution_activities` | Primary key `id`; unique `event_key`; `fk_contribution_user`: `user_id → users.id`; `fk_contribution_project`: `project_id → projects.id ON DELETE CASCADE`; `fk_contribution_issue`: `issue_id → issues.id ON DELETE CASCADE`. | `idx_contribution_user_date(user_id,created_at)`; `idx_contribution_project_date(project_id,created_at)`; `idx_contribution_date(created_at)`. |

The initializer declares InnoDB and `utf8mb4_unicode_ci`; it does not declare explicit `CHECK` constraints. Whether any live table has additional, missing, or differently defined constraints/indexes is unknown.

## Comparison with Phase 1 audit

| Area | Phase 1 source audit | Live Phase 2 finding |
|---|---|---|
| Database | MySQL 8.4 is the target; source uses environment-configured JDBC. | **Unverified:** no connection; server version and selected schema unknown. |
| Table inventory | Eight tables declared in `DatabaseInitializer`. | **Unknown:** actual table names/count not queried. |
| Columns and types | Source-declared fields documented above and in Phase 1 audit. | **Unknown:** no live column metadata queried. |
| Primary/foreign keys | Source-declared keys and cascades documented above. | **Unknown:** no live key metadata queried. |
| Indexes/constraints | Source-declared indexes and unique constraints documented above. | **Unknown:** no live index/constraint metadata queried. |
| Rows and relationships | Application source establishes intended relations and service access rules. | **Not inspected:** no row counts, user records, FK consistency, or relationship checks. No personal data was exported. |
| Database changes | No database operation performed. | **Confirmed:** no connection attempt and no SQL executed. |

The application initializer is additive for the tables/columns it handles (`CREATE TABLE IF NOT EXISTS` and selected conditional `ADD COLUMN`); it is not evidence that an existing database matches the complete declaration. No migration ledger or checked-in schema dump was identified in Phase 1.

## Password hash compatibility

- **Verified in source:** registration uses jBCrypt 0.4 `BCrypt.hashpw` with `BCrypt.gensalt(12)`; login uses `BCrypt.checkpw`; the declared storage column is `VARCHAR(60)`.
- **Live finding:** no hashes were read or exposed, and no existing hash sample was available for verification. The format, prefix, cost distribution, truncation, and integrity of actual stored values are therefore unknown.
- **Compatibility assessment:** standard jBCrypt hashes are expected to be reusable by a Spring Security BCrypt encoder when the stored hash is intact and the compatible prefix is supported. This expectation is **not a live-data verification**. Before cutover, test compatibility in memory against a controlled non-production hash and representative hashes through a process that never prints or exports hash strings. Preserve existing hashes; do not bulk re-hash without the user's password.

## File storage and metadata

- **Verified configuration:** `DEVSPHERE_STORAGE_DIR` is unset; source default is the relative path `devsphere-storage`. The application resolves the default from its process working directory. `.gitignore` excludes `devsphere-storage/`.
- **Filesystem check:** on reinspection, `DEVSPHERE_STORAGE_DIR` remained unset and the default path resolved under this repository workspace was **not found**. This only describes the workspace-relative path; the application may have been run with a different working directory or a separately configured storage root.
- **Database file metadata:** **not inspected**, because no DB connection was available. The source-declared `project_files` metadata schema appears above; actual metadata rows and metadata-to-file consistency are unknown.
- **Storage inventory:** no file bytes were read, copied, exported, or modified. Presence and contents of any external storage location remain unknown.

## Missing information and migration risks

1. **Connection blocker:** `DEVSPHERE_DB_USER` and `DEVSPHERE_DB_PASSWORD` are missing. The default JDBC URL alone is insufficient to authenticate.
2. **Schema drift:** live tables may be absent, older, or differ from the initializer; `IF NOT EXISTS` does not reconcile existing definitions.
3. **Data integrity:** user/project/member/file/issue/comment/activity/contribution counts, duplicate keys, orphan rows and enum distributions are unverified.
4. **Credential compatibility:** existing BCrypt prefixes/costs and values cannot be checked until a safe, authorized read-only inspection is possible.
5. **File durability:** the repository-relative default storage directory is absent; the true runtime storage root, volume persistence and metadata/bytes correspondence are unknown.
6. **Cascade behavior:** source declares project/issue cascades and explicit contribution detachment on project deletion. Live FK actions may differ and must be inspected before reproducing deletion behavior.
7. **Privacy:** no user records or personal information were queried or exported. A later approved inventory should use aggregate counts and redact values; never include email addresses, names, credentials, or hash strings in reports.

## Recommended next steps

1. Configure `DEVSPHERE_DB_USER` and `DEVSPHERE_DB_PASSWORD` for the process through the secret manager or approved local environment. `DEVSPHERE_DB_URL` may remain unset if the default database URL is correct.
2. Confirm with the database owner that the configured connection is the intended environment and is restricted to read-only privileges. Do not use DDL/DML credentials for inventory.
3. Re-run the inventory with metadata-only catalog queries for server/database identity, tables, columns, PK/FK/index/constraint definitions, plus aggregate row counts and relationship-integrity checks. Exclude all personal values and password hashes.
4. Check the actual `DEVSPHERE_STORAGE_DIR` used by the running application and inventory only file counts/byte totals and metadata correspondence; do not export file contents.
5. Record schema drift against this source-declared baseline, validate BCrypt safely, and document backup/restore status before proposing any migration.
6. Keep backend implementation and all schema/data changes paused until the inventory is complete and separately approved.

## Phase 2 conclusion

The requested **live database inspection could not be completed** because `DEVSPHERE_DB_USER` and `DEVSPHERE_DB_PASSWORD` are missing. No connection was attempted and no SQL or database change was made. Only source-declared schema and safe local storage-configuration checks are reported. This document does not claim that any table, row, hash or file was verified in the live database/environment.
