# DevSphere 2.0 — Proposed Architecture

**Status:** proposed target design; no application code created in Phase 1.

## Repository layout

```text
devsphere-2.0/
├── frontend/
│   ├── package.json
│   ├── next.config.js
│   ├── tailwind.config.js
│   └── src/
│       ├── app/                     # Next.js App Router routes and layouts
│       ├── components/              # Shared UI, forms, tables and charts
│       ├── features/                # Feature-specific UI and API clients
│       ├── lib/                     # Fetch client, validation and shared helpers
│       └── styles/
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/devsphere/
│       │   ├── DevSphereApplication.java
│       │   ├── config/              # Security, web, serialization, properties
│       │   ├── controller/          # HTTP boundary, request/response DTOs
│       │   ├── service/             # Business rules and authorization
│       │   ├── repository/          # Spring JDBC repositories / SQL
│       │   ├── domain/              # Domain models and enums
│       │   ├── dto/                 # API request and response types
│       │   ├── exception/           # Consistent API error mapping
│       │   └── storage/             # Validated project-file storage abstraction
│       └── src/test/
├── database/
│   ├── migrations/                  # Reviewed, versioned schema changes
│   └── README.md                    # Baseline/backup/restore procedure
├── docs/
│   ├── MIGRATION_AUDIT.md
│   ├── NEW_ARCHITECTURE.md
│   ├── API_PLAN.md
│   └── MIGRATION_ROADMAP.md
└── README.md
```

The tree is a recommendation, not a statement that these directories already exist.

## Backend

Use a single Spring Boot 3.x application compatible with Java 21, Spring Web, Spring Security, validation, Maven and the existing MySQL 8.4 database. Start with **Spring JDBC** (`JdbcTemplate`/named parameters) rather than immediately remapping the current tables to JPA: the existing persistence layer is hand-written JDBC and the schema is an established compatibility boundary. Re-evaluate JPA only if entity/relationship requirements justify the added mapping and migration complexity. Do not mix JPA and JDBC casually for the same write paths.

Request flow:

```text
Next.js client
    → Controller (HTTP validation, DTO mapping)
    → Service (business rules, authorization, transaction boundary)
    → Repository (parameterized SQL)
    → MySQL 8.4
```

Use Spring Security to establish an authenticated principal and enforce request access. Service methods must still check project membership/ownership for resource-level authorization. Keep response DTOs separate from database/domain objects so `password_hash`, storage paths and internal persistence fields cannot leak. Map validation, forbidden/not-found, conflict and unexpected errors into a consistent JSON contract without including SQL details or secrets.

For browser authentication, prefer an opaque server-managed session with a secure HttpOnly cookie if frontend and backend deployment permit it; apply CSRF protection for cookie-authenticated mutations. If separated origins are required, configure a narrow CORS allowlist and credential handling. Select and document the final deployment/session strategy before implementation.

Use Spring-managed transactions for multi-write operations: project plus owner membership, issue plus history, comment plus history, and contribution recording. Preserve existing point and event-key behavior. Keep the file-storage implementation behind an interface so local storage can be retained during initial migration and moved to shared/object storage later without changing controllers.

## Database and migrations

Use the existing schema as the compatibility baseline. During the initial transition:

- Connect to the reviewed MySQL schema; do not create a replacement schema or erase data.
- Introduce versioned, reviewed migration scripts only after capturing the actual live schema and confirming backup/restore. Baseline an existing deployment rather than replaying initial `CREATE TABLE` scripts over it.
- Disable destructive automatic ORM DDL (`ddl-auto=validate` or `none` if ORM is introduced). Do not allow application startup to reset or implicitly rewrite tables.
- Preserve current keys, enum values, timestamp meaning, `event_key` uniqueness, and foreign-key delete behavior unless an approved migration explicitly changes them.
- Keep operational backups and environment-specific credentials outside source control.

## Frontend

Use Next.js App Router with React, JavaScript and Tailwind CSS. Organize by route and feature; share navigation, accessible form controls, loading/empty/error states, tables, dialogs, project member controls, issue forms/comments, file actions and contribution visualizations. Keep API calls in feature clients under `src/features/` or a shared `src/lib/` client rather than embedding request logic in each component.

Suggested route areas:

```text
app/
├── (auth)/login/
├── (auth)/register/
├── dashboard/
├── profile/[username]/
├── projects/
│   └── [projectId]/
│       ├── members/
│       ├── files/
│       └── issues/
│           └── [issueId]/
├── issues/
└── contributions/
```

Route protection is a usability aid only; the backend remains the authorization authority. Client-rendered pages must not receive the password hash or filesystem paths.

## Reuse boundaries

- Port and test business rules from the existing service layer; adapt them to dependency injection, authenticated principals, transactions and REST error handling.
- Reuse SQL/domain knowledge from the DAOs, not their static JDBC connection pattern as-is.
- Adapt the Java records to server domain/API DTO types. Never serialize the existing `User` record directly because it includes `passwordHash`.
- Replace Swing UI behavior with responsive React pages/components. Reuse user-facing workflows, not Swing widgets or event handling.
- Keep the initial schema stable. Normalizing skills, changing storage backends, adding roles, or altering score rules should be separate approved changes.

## Cross-cutting quality gates

- Unit tests for service rules and authorization; repository tests against MySQL-compatible integration infrastructure; API tests for status/body/security behavior; frontend component and browser-flow tests.
- Verify migrations on a production-like copy and practice backup restore before cutover.
- Check that all resource endpoints enforce permissions, all output is DTO-filtered, uploads enforce server-side limits, and cookies/CSRF/CORS match the deployment model.
- Observe API errors and database/storage health without logging passwords, BCrypt hashes, session identifiers or file contents.
