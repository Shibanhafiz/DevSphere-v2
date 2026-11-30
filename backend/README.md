# DevSphere Backend

Spring Boot 3.5 / Java 21 REST API for DevSphere. Persistence currently uses parameterized Spring JDBC against the source-declared schema as a provisional reference. **The live MySQL schema has not been verified.** No Hibernate DDL or automatic migration runs in this project.

## Requirements

- JDK 21
- Maven 3.9+
- MySQL 8.4 with a provisioned schema matching the mappings, after live schema review

## Configure and run (PowerShell)

Set environment variables in the same PowerShell session that runs Maven:

```powershell
$env:DEVSPHERE_DB_URL = 'jdbc:mysql://localhost:3306/devsphere_v2?useSSL=true&serverTimezone=UTC'
$env:DEVSPHERE_DB_USER = '<database-user>'
$env:DEVSPHERE_DB_PASSWORD = '<database-password>'
$env:DEVSPHERE_STORAGE_DIR = 'devsphere-storage'
$env:DEVSPHERE_MAX_FILE_SIZE_MB = '25'
$env:DEVSPHERE_COOKIE_SECURE = 'false'
$env:DEVSPHERE_CORS_ALLOWED_ORIGINS = 'http://localhost:3000,http://127.0.0.1:3000,http://localhost:3100,http://127.0.0.1:3100'
mvn spring-boot:run
```

Or build and run the packaged application:

```powershell
mvn clean package
java -jar target\devsphere-backend-2.0.0-SNAPSHOT.jar
```

Defaults are `PORT=8080`, storage directory `devsphere-storage`, and file limit 25 MiB. Keep credentials outside source control. For HTTPS deployments, set `DEVSPHERE_COOKIE_SECURE=true`; deployment itself is outside this phase.

The process can start without DB credentials to allow non-database startup checks. It emits a clear warning; database-backed requests return `503` until both `DEVSPHERE_DB_USER` and `DEVSPHERE_DB_PASSWORD` are set. A started process without verified database access is **not** evidence of integration.

## Frontend connection

The V2 frontend uses this API exclusively; mock repositories have been removed. Set `NEXT_PUBLIC_API_BASE_URL=http://localhost:8080` in `frontend/.env.local` (see `frontend/.env.example`). `frontend/src/lib/api/client.js` includes session cookies and obtains/sends the CSRF token for writes. Register or sign in through `/login` or `/register`; all other pages require an authenticated session.

## Database and storage safety

- Never enable `spring.jpa.hibernate.ddl-auto=create`, `create-drop`, or `update`; this module does not use JPA.
- Do not run `DatabaseInitializer` from the Swing application or automatic SQL migrations as part of this backend.
- Source schema mappings are provisional. Confirm all required tables, profile columns, foreign keys, cascades, enum definitions, and sizes against the live V2 database before connecting.
- V2 defaults to `devsphere_v2`. The V1 Swing application continues to use `devsphere`; keep the two databases separate.
- `database/seed.sql` is an unexecuted, manually reviewed seed script for `devsphere_v2`. It has not been applied and must never be pointed at V1.
- Uploaded files use generated names under the configured storage root. The root must be private to the application account and backed up according to local operations policy.

## Tests

Run the backend unit suite:

```powershell
mvn clean test
```

The suite uses Mockito and temporary local storage; it does not connect to MySQL. There are no fabricated MySQL integration tests. See [the API contract](../docs/API_CONTRACT.md) for routes, request/response shapes, authorization, pagination, and known limitations.
