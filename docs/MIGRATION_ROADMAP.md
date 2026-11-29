# DevSphere 2.0 — Migration Roadmap

**Status:** Phase 1 planning deliverable. Phase 2 has not started. Do not proceed with implementation or database changes until approved.

## Principles and gates

- Keep the existing desktop application and MySQL data intact while the web replacement is built and validated.
- Treat current source-declared schema and behavior as a baseline, but inspect the intended live database and file store before designing data migration.
- Use additive, reviewed schema changes; do not drop/recreate/reset the database or run the desktop initializer as a migration mechanism.
- Gate any production cutover on validated backup/restore, bcrypt compatibility, permission tests, file integrity checks and reconciliation of contribution totals.
- Preserve existing behavior first. Changes to visibility, roles, scoring, skill normalization, or deletion semantics require explicit product approval.

## Recommended sequence

| Phase | Work | Exit criteria |
|---|---|---|
| **1. Existing project audit and migration planning** | Completed in this documentation-only pass: trace Swing/JDBC/service behavior, document declared schema and gaps, propose architecture, API plan and sequence. No source or database changes. | Four Phase 1 documents reviewed and approved; acknowledge that live database contents were not inspected. |
| **2. Read-only environment discovery and baseline** | With explicit database/storage access approval, record the target MySQL version, actual `SHOW CREATE TABLE`/indexes/constraints, counts by table, enum distributions, null/orphan/duplicate checks, and file metadata-to-byte reconciliation. Capture a verified backup/restore plan. Never print credentials or hash values. | Signed-off data/schema inventory, restore-tested backup, migration mapping and identified drift; no destructive changes. |
| **3. Lock product/security decisions** | Confirm session-cookie vs other auth strategy, CORS/CSRF deployment model, public profile fields, leaderboard visibility, project deletion/retention semantics, error contract, pagination, skills API shape and whether any new roles or delete actions are in scope. | Approved API/security decisions and permission matrix; no undocumented assumptions. |
| **4. Backend foundation** | Create Spring Boot 3 / Java 21 Maven service; configure externalized MySQL settings, API error mapping and health checks; add Spring Security; set up repository/service/controller structure and test infrastructure. Begin with JDBC to match the current schema. | Backend starts without implicit/destructive DDL; safe health endpoint, authenticated principal flow, tests and database connection verified against a non-production environment. |
| **5. Compatibility and domain services** | Port behavior in small slices: auth/profile; projects/members; issues/comments/history; files; contributions/analytics. Add DTOs and service-level authorization. Preserve event keys, point values, transaction boundaries and database cascades. | Focused unit/repository/API tests pass; BCrypt samples verify; tests cover non-member/owner/uploader denials and status transitions. |
| **6. Frontend foundation and feature slices** | Create Next.js/React/JavaScript/Tailwind app, shared layout/components, API client, auth experience and responsive routes. Deliver profile, projects/members, issues/comments, file actions, contribution/leaderboard/analytics in increments against the API. | Browser flows pass for registration/login/logout and representative permitted/denied access; loading/empty/error states and accessibility reviewed. |
| **7. Data/file migration rehearsal** | On a restorable copy, apply only approved additive/versioned changes. Verify imported or retained users, projects, memberships, issues, comments, issue history, contribution rows and files. Compare counts, FK relationships and score/heatmap/leaderboard outputs. | Reconciliation report matches agreed tolerances; backup restore and rollback are rehearsed; no unexplained data loss or score changes. |
| **8. Deployment and cutover** | Deploy web services with monitored configuration, TLS, secure cookies, CSRF/CORS policy, persistent/shared file storage and database backups. Plan desktop write freeze or a clearly defined coexistence window so records are not inconsistently changed by both apps. | Smoke/security checks, monitoring/alerts, operational runbook, rollback decision and owner approval; cutover only after explicit go/no-go. |
| **9. Stabilization and retirement decision** | Monitor errors, authorization denials, storage health, query performance and scoring reconciliation. Keep the desktop app/source available until retention and rollback windows close. | Product owner accepts web behavior/data; only then decide whether to decommission desktop paths or change database structures. |

## Initial migration order

1. Create a verified schema/data/file inventory and backup; **do not** perform migration against production first.
2. Validate Spring Security BCrypt matching against representative hashes without exporting hashes or plaintext.
3. Implement read paths and auth/profile using unchanged tables; verify privacy and session behavior.
4. Implement project/member authorization before exposing project files, issues or analytics.
5. Implement issue/comment transactions and contribution writes while comparing event-level results with the existing rules.
6. Integrate file storage after confirming the old storage root, path mapping and recoverability.
7. Complete the frontend feature-by-feature, then rehearse migration and cutover.

## Approval checkpoint

Phase 1 deliverables are the audit, architecture, API plan and roadmap. **Wait for explicit approval before starting Phase 2**, including any live database/storage inspection, application changes, schema migrations, dependency changes or data movement.
