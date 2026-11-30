# Database setup

Two databases are kept separate:

| Module | Database | Purpose |
|---|---|---|
| V1 Swing desktop app | `devsphere` | Existing application and data; do not overwrite |
| V2 Spring Boot API + Next.js frontend | `devsphere_v2` | Web integration |

Create the V1 database once, without creating application tables manually:

```sql
CREATE DATABASE devsphere CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Create the V2 database separately:

```sql
CREATE DATABASE devsphere_v2 CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

At startup, `DatabaseInitializer` performs additive, idempotent initialization. It creates missing tables and adds supported columns without dropping tables or resetting existing records.

The current schema covers:

- `users` and developer profile fields
- `projects` and `project_members`
- `project_files`
- `issues`, `issue_comments`, and `issue_activity`
- `contribution_activities`

Use these environment variables for V2 (the backend default also targets `devsphere_v2`):

```text
DEVSPHERE_DB_URL=jdbc:mysql://localhost:3306/devsphere_v2
DEVSPHERE_DB_USER=your_mysql_user
DEVSPHERE_DB_PASSWORD=your_mysql_password
```

The V1 Swing app requires `DEVSPHERE_DB_URL=jdbc:mysql://localhost:3306/devsphere` when run with explicit variables. The `.env.example` file is a safe reference only. The applications read operating-system environment variables; they do not load `.env` automatically. Never commit real credentials.

`database/seed.sql` contains a manually reviewed V2 seed script. It is not executed by the application or build, has not been applied, and only targets `devsphere_v2`. Do not run it against `devsphere`.

Project files default to `devsphere-storage` and are constrained by the configured file-size/type and permission checks. Keep that local directory out of Git.

## Connection test

After building and copying dependencies, run:

```powershell
mvn dependency:copy-dependencies
java -cp "target/classes;target/dependency/*" com.devsphere.DatabaseTest
```

The test verifies the connection and selected database with `SELECT DATABASE()` and never prints the password.
