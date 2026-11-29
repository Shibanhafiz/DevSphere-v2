# DevSphere Backend

Spring Boot 3.5 / Java 21 REST API for DevSphere. Persistence currently uses parameterized Spring JDBC against the source-declared schema as a provisional reference. **The live MySQL schema has not been verified.** No Hibernate DDL or automatic migration runs in this project.

## Requirements

- JDK 21
- Maven 3.9+
- MySQL 8.4 with a provisioned schema matching the mappings, after live schema review

## Configure and run (PowerShell)

Set environment variables in the same PowerShell session that runs Maven:

```powershell
$env:DEVSPHERE_DB_URL = 'jdbc:mysql://localhost:3306/devsphere?useSSL=true&serverTimezone=UTC'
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

Set `NEXT_PUBLIC_API_BASE_URL=http://localhost:8080` in the frontend environment when ready to connect it. `frontend/src/lib/api/client.js` includes session cookies and obtains/sends the CSRF token for writes. The current frontend pages continue to use mock data; this backend does not replace or activate those mock operations.

## Database and storage safety

- Never enable `spring.jpa.hibernate.ddl-auto=create`, `create-drop`, or `update`; this module does not use JPA.
- Do not run `DatabaseInitializer` from the Swing application or automatic SQL migrations as part of this backend.
- Source schema mappings are provisional. Confirm all required tables, profile columns, foreign keys, cascades, enum definitions, and sizes against the live database before connecting.
- Uploaded files use generated names under the configured storage root. The root must be private to the application account and backed up according to local operations policy.

## Tests

Run the backend unit suite:

```powershell
mvn clean test
```

The suite uses Mockito and temporary local storage; it does not connect to MySQL. There are no fabricated MySQL integration tests. See [the API contract](../docs/API_CONTRACT.md) for routes, request/response shapes, authorization, pagination, and known limitations.
