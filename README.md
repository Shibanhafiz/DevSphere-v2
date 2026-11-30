# DevSphere-V2

### Developer collaboration platform — Spring Boot API + Next.js frontend

[![Java](https://img.shields.io/badge/Java-21-orange)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-6DB33F)](https://spring.io/projects/spring-boot)
[![Next.js](https://img.shields.io/badge/Next.js-React-black)](https://nextjs.org/)
[![MySQL](https://img.shields.io/badge/MySQL-8.4-4479A1)](https://www.mysql.com/)
[![Maven](https://img.shields.io/badge/Build-Maven-C71A36)](https://maven.apache.org/)
[![npm](https://img.shields.io/badge/npm-Next.js-CB3837)](https://nodejs.org/)

DevSphere 2.0 is a web-based developer collaboration platform. It consists of a **Spring Boot 3.5 / Java 21 REST API backend** and a **Next.js React frontend**, backed by MySQL 8.4. It provides developer profiles, project and file management, issue tracking, and contribution analytics through a REST API — no Swing desktop UI.

Repository: <https://github.com/Shibanhafiz/DevSphere>

## Versions

| Version | Component | Database | Status |
|---|---|---|---|
| **V2** | Spring Boot backend + Next.js frontend | `devsphere_v2` | Current web platform |
| V1 | Java Swing desktop application | `devsphere` | Legacy desktop app (still present under `src/`) |

V1 and V2 use **separate databases**. Do not point the V2 backend at the existing V1 `devsphere` database.

## Technology stack

### V2 backend (`backend/`)

| Technology | Purpose | Version |
|---|---|---|
| Java | Application language and runtime | 21 |
| Spring Boot | REST API framework | 3.5.7 |
| Spring Web | HTTP controllers | Spring Boot |
| Spring Security | Authentication and authorization | Spring Boot |
| Spring Validation | Request validation | Spring Boot |
| Spring JDBC / Spring Data JPA | Database access | Spring Boot |
| MySQL Connector/J | MySQL JDBC driver | Runtime |
| BCrypt | Password hashing | jbcrypt 0.4 |
| Maven | Dependency management and build | `backend/pom.xml` |

### V2 frontend (`frontend/`)

| Technology | Purpose | Version |
|---|---|---|
| Next.js | React web framework | `frontend/package.json` |
| React | UI library | Next.js |
| JavaScript | Application language | Next.js |
| Tailwind CSS | Styling | Next.js |
| npm | Package management | `frontend/package.json` |

### V1 legacy (`src/`)

| Technology | Purpose | Version |
|---|---|---|
| Java | Desktop application language | 21 |
| Java Swing | Desktop UI | JDK 21 |
| JDBC | Database access | JDK 21 |
| Maven | Build | root `pom.xml` |

## Architecture

V2 follows a layered REST architecture:

```text
Next.js client
    → Controller (HTTP validation, DTO mapping)
    → Service (business rules, authorization, transaction boundary)
    → Repository (parameterized SQL)
    → MySQL 8.4
```

- Browser authentication uses server-managed sessions with CSRF protection for cookie-authenticated writes.
- Response DTOs are kept separate from domain objects so internal fields (e.g. password hashes, storage paths) never leak.
- Uploaded files use generated names under a configured private storage root.
- No Hibernate DDL or automatic migration runs at startup. Schema changes are manual and reviewed.

## Installation and setup

### Prerequisites

- Java 21 on `PATH`
- Maven on `PATH`
- MySQL 8.4 server
- Node.js and npm (for the V2 frontend)

### Databases

Create and keep the V1 and V2 databases separate:

```sql
CREATE DATABASE devsphere CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE devsphere_v2 CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

V2 does not run DDL at startup. Its schema and optional seed script are in [`database/`](database/) for manual review against `devsphere_v2`. The seed script has not been executed.

### Configure environment variables

The applications read `DEVSPHERE_DB_URL`, `DEVSPHERE_DB_USER`, and `DEVSPHERE_DB_PASSWORD` from the operating-system environment, not from `.env`. Copy `.env.example` as a reference and supply your own credentials at runtime. Never commit real credentials.

V2 backend defaults to `jdbc:mysql://localhost:3306/devsphere_v2`. V1 defaults to `jdbc:mysql://localhost:3306/devsphere`.

V2 PowerShell example (set your own credentials in the session):

```powershell
$env:DEVSPHERE_DB_URL = "jdbc:mysql://localhost:3306/devsphere_v2"
$env:DEVSPHERE_DB_USER = "<your-mysql-user>"
$env:DEVSPHERE_DB_PASSWORD = "<your-mysql-password>"
$env:DEVSPHERE_STORAGE_DIR = "devsphere-storage"
$env:DEVSPHERE_MAX_FILE_SIZE_MB = "25"
$env:DEVSPHERE_COOKIE_SECURE = "false"
$env:DEVSPHERE_CORS_ALLOWED_ORIGINS = "http://localhost:3000,http://127.0.0.1:3000"
```

## Build and run V2 (Spring Boot API + Next.js frontend)

Terminal 1 — API (defaults to port 8080 and `devsphere_v2`):

```powershell
Set-Location backend
mvn spring-boot:run
```

Or build and run the packaged JAR:

```powershell
Set-Location backend
mvn clean package
java -jar target\devsphere-backend-2.0.0-SNAPSHOT.jar
```

Terminal 2 — frontend:

```powershell
Set-Location frontend
npm install
Copy-Item .env.example .env.local
npm run dev
```

`NEXT_PUBLIC_API_BASE_URL` must be the backend origin only (for example `http://localhost:8080`), without a trailing `/api`. Open [http://localhost:3000](http://localhost:3000). Sign in at `/login` with a database-backed account; registration is available at `/register`. All projects, issues, files, profile, and contribution pages read and write through the REST API. No mock/demo repository remains in the frontend.

## Build and run V1 (Swing desktop) — legacy

```powershell
mvn clean package
mvn dependency:copy-dependencies
java -cp "target/classes;target/dependency/*" com.devsphere.Main
```

On first launch, register a user, sign in, and use the navigation panel to create projects, add members, manage issues/files, and review contribution data.

## Project structure

```text
DevSphere/
├── pom.xml                  # V1 Swing build
├── README.md
├── .env.example
├── database/                # V2 schema/seed reference scripts (not auto-applied)
├── backend/                 # V2 Spring Boot REST API
│   ├── pom.xml              # V2 build (devsphere-backend 2.0.0-SNAPSHOT)
│   └── src/
├── frontend/                # V2 Next.js client
│   ├── package.json
│   └── src/
├── docs/
├── devsphere-storage/       # V2 local file storage root
├── src/                     # V1 Swing application
│   ├── main/java/com/devsphere/
│   │   ├── Main.java
│   │   ├── DatabaseConnection.java
│   │   ├── DatabaseTest.java
│   │   ├── config/
│   │   ├── dao/
│   │   ├── model/
│   │   ├── service/
│   │   └── ui/
│   └── test/java/com/devsphere/
```

## Testing

V2 backend unit suite (Mockito, temporary local storage; no MySQL connection):

```powershell
Set-Location backend
mvn clean test
```

Backend compile:

```powershell
Set-Location backend
mvn -q -DskipTests compile
```

Frontend static checks and build:

```powershell
Set-Location frontend
npm run lint
npm run build
```

V1 automated unit tests:

```powershell
mvn test
mvn clean test
```

A live MySQL server and configured environment variables are required for database startup, integration testing, and full manual UI verification. See [docs/DATABASE.md](docs/DATABASE.md).

## Future enhancements

Possible future work includes live database integration tests, a public profile directory, structured skill proficiency data, CI checks, and file checksums/version history. These are not presented as completed features.

## Project information and license

DevSphere is an academic project associated with AITM, Bhatkal, intended to demonstrate software engineering and collaboration-platform concepts. No `LICENSE` file is currently present; add an institution-approved license before distributing the repository as an open-source project.

## GitHub presentation suggestions

Suggested repository description: `A Spring Boot and Next.js developer collaboration platform featuring project management, issue tracking, file management, and contribution analytics.`

Suggested topics: `java`, `spring-boot`, `nextjs`, `react`, `mysql`, `jdbc`, `maven`, `rest-api`, `project-management`, `developer-tools`
