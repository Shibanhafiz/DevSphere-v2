# DevSphere

### Build. Collaborate. Track. Grow.

[![Java](https://img.shields.io/badge/Java-21-orange)](https://www.oracle.com/java/)
[![Swing](https://img.shields.io/badge/UI-Java%20Swing-blue)](https://docs.oracle.com/en/java/javase/21/docs/api/java.desktop/module-summary.html)
[![MySQL](https://img.shields.io/badge/MySQL-8.4-4479A1)](https://www.mysql.com/)
[![JDBC](https://img.shields.io/badge/Database-JDBC-6DB33F)](https://docs.oracle.com/en/java/javase/21/docs/api/java.sql/module-summary.html)
[![Maven](https://img.shields.io/badge/Build-Maven-C71A36)](https://maven.apache.org/)

DevSphere is a pure Java desktop platform for developer collaboration and project intelligence. It combines developer profiles, project and file management, issue tracking, and transparent contribution analytics in one Java Swing application.

Repository: <https://github.com/Shibanhafiz/DevSphere>

## Project overview

DevSphere was developed as an academic Java desktop application at AITM, Bhatkal. It is intended for student developers and small teams that need a shared place to organize projects, discuss issues, manage files, and review recorded collaboration activity. Unlike a basic project list, it connects project work, issue history, team membership, profiles, and contribution statistics while keeping the implementation local, inspectable, and database-backed.

## Feature showcase

- **Authentication and security:** registration, BCrypt password hashing, login, sessions, validation, and database-backed credentials supplied through environment variables.
- **Developer profiles:** editable biographies, headlines, skills, social links, visibility, completion indicators, and profile previews.
- **Project management:** project creation/editing, statuses, ownership, membership, project details, and permission checks.
- **Project file management:** upload, download, delete, size/type validation, local storage, and project-member access checks.
- **Issue tracking:** bugs, tasks and features with priorities, statuses, assignees, due dates, comments, and activity history.
- **Contribution intelligence:** recorded activities, configurable points, score breakdowns, recent activity, leaderboard, project analytics, and a real-data contribution heatmap.
- **Dashboard and analytics:** Swing navigation for dashboard, profile, projects, issues, and contributions.

## Screenshots

No application screenshots are currently stored in this repository. Add real screenshots under `screenshots/` after running the application; do not use mock images or private data. Suggested filenames are:

`screenshots/login.png` · `screenshots/dashboard.png` · `screenshots/profile.png` · `screenshots/project-details.png` · `screenshots/issue-details.png` · `screenshots/contribution-heatmap.png`

See [docs/SCREENSHOTS.md](docs/SCREENSHOTS.md) for capture guidance.

## Technology stack

| Technology | Purpose | Version/source |
|---|---|---|
| Java | Application language and runtime | 21 (`maven.compiler.release`) |
| Java Swing | Desktop user interface | JDK 21 `java.desktop` |
| MySQL | Relational persistence | 8.4 target server |
| JDBC | Database access API | JDK 21 `java.sql` |
| MySQL Connector/J | MySQL JDBC driver | 9.1.0, from `pom.xml` |
| Maven | Dependency management and build | `pom.xml` |
| BCrypt | Password hashing and verification | jbcrypt 0.4 |
| Java I/O/NIO | Local project-file storage and safe paths | JDK 21 |
| JUnit Jupiter | Unit tests | 5.11.0, test scope |

## Architecture

```mermaid
flowchart LR
    User[User] --> UI[Java Swing UI]
    UI --> Logic[Services and business logic]
    Logic --> DAO[JDBC DAOs]
    DAO --> MySQL[(MySQL 8.4)]
    Logic --> Storage[(Local filesystem storage)]
```

The application is organized into models, DAOs, services, configuration, and Swing UI panels. Database initialization is additive and idempotent; it does not reset existing records. Project files are stored locally, while metadata and application data are stored in MySQL.

## Installation and setup

### Prerequisites

- Java 21 on `PATH`
- Maven on `PATH`
- MySQL 8.4 server
- VS Code with a Java extension pack (optional)

### Clone and open

```powershell
git clone https://github.com/Shibanhafiz/DevSphere.git
cd DevSphere
code .
```

### Databases

V1 (Swing desktop app) and V2 (Spring Boot API + Next.js frontend) use separate databases. Do not point V2 at the existing V1 data.

```sql
CREATE DATABASE devsphere CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE devsphere_v2 CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

V1 creates/migrates its tables at startup. The V2 backend does not run DDL; its schema and optional seed script are in [`database/`](database/) for manual review. The seed script has not been executed and only targets `devsphere_v2`. See [docs/DATABASE.md](docs/DATABASE.md).

### Configure environment variables

The applications read `DEVSPHERE_DB_URL`, `DEVSPHERE_DB_USER`, and `DEVSPHERE_DB_PASSWORD` from the operating-system environment, not from `.env`. The V2 backend defaults to `jdbc:mysql://localhost:3306/devsphere_v2`; V1 defaults to `jdbc:mysql://localhost:3306/devsphere`. Copy `.env.example` as a reference and supply your own credentials at runtime. Never commit real credentials.

V2 PowerShell example (set your own credentials in the session; values are not stored in the repository):

```powershell
$env:DEVSPHERE_DB_URL = "jdbc:mysql://localhost:3306/devsphere_v2"
$env:DEVSPHERE_DB_USER = "<your-mysql-user>"
$env:DEVSPHERE_DB_PASSWORD = "<your-mysql-password>"
$env:DEVSPHERE_STORAGE_DIR = "devsphere-storage"
$env:DEVSPHERE_MAX_FILE_SIZE_MB = "25"
$env:DEVSPHERE_COOKIE_SECURE = "false"
$env:DEVSPHERE_CORS_ALLOWED_ORIGINS = "http://localhost:3000,http://127.0.0.1:3000"
```

### Build and run V1 (Swing)

```powershell
mvn clean package
mvn dependency:copy-dependencies
java -cp "target/classes;target/dependency/*" com.devsphere.Main
```

On first launch, register a user, sign in, and use the navigation panel to create projects, add members, manage issues/files, and review contribution data.

### Build and run V2 (Spring Boot API + Next.js frontend)

Terminal 1 — API (defaults to port 8080 and `devsphere_v2`):

```powershell
Set-Location backend
mvn spring-boot:run
```

Terminal 2 — frontend:

```powershell
Set-Location frontend
npm install
Copy-Item .env.example .env.local
npm run dev
```

`NEXT_PUBLIC_API_BASE_URL` must be the backend origin only (for example `http://localhost:8080`), without a trailing `/api`. Sign in at `/login` with a database-backed account; registration is available at `/register`. All projects, issues, files, profile, and contribution pages read and write through the REST API. No mock/demo repository remains in the frontend.

## Project structure

```text
DevSphere/
├── pom.xml                  # V1 Swing build
├── README.md
├── .env.example
├── database/                # V2 schema/seed reference scripts (not auto-applied)
├── backend/                 # V2 Spring Boot REST API
├── frontend/                # V2 Next.js client
├── docs/
├── screenshots/
└── src/                     # V1 Swing application
    ├── main/java/com/devsphere/
    │   ├── Main.java
    │   ├── DatabaseConnection.java
    │   ├── DatabaseTest.java
    │   ├── config/
    │   ├── dao/
    │   ├── model/
    │   ├── service/
    │   └── ui/
    └── test/java/com/devsphere/
```

## Testing

Automated unit tests:

```powershell
mvn test
mvn clean test
```

Package verification:

```powershell
mvn clean package
```

The automated V1 tests cover authentication, profile, and project service behavior. A live MySQL server and configured environment variables are required for database startup, integration testing, and full manual UI verification. See [docs/DATABASE.md](docs/DATABASE.md).

V2 verification commands:

```powershell
# Backend compile (unit tests require a configured test database)
mvn -q -DskipTests compile

# Frontend static checks
cd frontend
npm run lint
npm run build
```

End-to-end verification still requires a provisioned `devsphere_v2` schema, a running API, and a database-backed account. No SQL is executed by the build.

## Future enhancements

Possible future work includes live database integration tests, moving remaining database refreshes off the Swing event-dispatch thread, a public profile directory, structured skill proficiency data, CI checks, and file checksums/version history. These are not presented as completed features.

## Project information and license

DevSphere is an academic Java desktop application project associated with AITM, Bhatkal, intended to demonstrate software engineering and collaboration-platform concepts. No `LICENSE` file is currently present; add an institution-approved license before distributing the repository as an open-source project.

## GitHub presentation suggestions

Suggested repository description: `A Java Swing developer collaboration platform featuring project management, issue tracking, file management, and contribution analytics.`

Suggested topics: `java`, `java-swing`, `mysql`, `jdbc`, `maven`, `desktop-application`, `project-management`, `developer-tools`
