# VulnFollowUp

Internal platform to manage and prioritise vulnerabilities. Intermodular project, 2nd year DAM (2026-2027).

> Work in progress. The backend (REST API) and the web client (`frontend/`) are integrated on `main`; the Android client (`android-app/`) includes login, list, filters and detail on `main` (the status-update screen C11 is on its feature branch).

## Description

VulnFollowUp helps a security team keep track of vulnerabilities found in the company's assets:

- Register **assets** (APIs, servers, databases, web applications) and the **ICT providers** that run them.
- Register **vulnerabilities** with their CVSS 3.1 / 4.0 assessment, affected assets, status workflow (`ABIERTA` → `PENDIENTE_REMEDIACION` → `RESUELTA` → `CERRADA`), assignee, due date and remediation comments.
- **Prioritise** them: the operational priority combines the CVSS severity with whether an affected asset is in production, exposed to the Internet, or the due date has passed. A provider is flagged (DORA rule) when it is critical and has an open critical vulnerability.
- **Import** vulnerabilities in bulk from a JSON file. The import runs in the background and is all-or-nothing.
- Show a **dashboard** with totals by severity and status, overdue vulnerabilities and flagged providers.
- Three roles: `ADMIN`, `ANALYST` and `VIEWER`.

## Architecture

Layered Spring Boot monolith that serves a JSON REST API over HTTPS:

```
Clients (web, Android, Postman)  --HTTPS + JWT-->  security  ->  controller  ->  service  ->  repository / DAO  ->  PostgreSQL 17
```

| Layer | Package | Responsibility |
|---|---|---|
| Security | `security` | JWT filter, BCrypt, roles |
| Controllers | `controller` | REST endpoints, role checks (`@PreAuthorize`), error format |
| Services | `service` | Business rules and transactions |
| Data access | `repository` | Spring Data JPA repositories and `DashboardDao` (plain JDBC with `JdbcTemplate`) |
| Model | `domain`, `dto` | JPA entities and the objects exchanged with the clients |
| Config | `config` | OpenAPI, initial data load and the import `ExecutorService` |

Concurrency: imports run on a fixed-size `ExecutorService`; their counters (`ImportMetrics`) are `AtomicInteger`s shared by all the worker threads, checked by a race-condition test (`ImportMetricsConcurrencyTest`); two analysts editing the same vulnerability are handled with optimistic locking (`@Version`).

More detail (stack versions, layers, concurrency and security): [`docs/memoria/ficha-tecnica.md`](docs/memoria/ficha-tecnica.md). Design decisions: [`docs/DECISIONES.md`](docs/DECISIONES.md).

## Requirements

- Java 21 or newer (the project compiles for Java 21). The JDK includes `keytool`, used to create the HTTPS certificate.
- Docker Desktop (runs the PostgreSQL 17 database)
- IntelliJ IDEA or Maven 3.9 (the Maven Wrapper `mvnw` is included)
- Postman (optional, to run the API tests)


For the Android C01 skeleton: Android Studio, Android SDK Platform 37 and the configured JDK 25 Gradle toolchain. A device or emulator running API 26 or higher is required to run the app. The recorded device tests used API 37.

## Installation

1. Clone the repository.
2. Copy `.env.example` to `.env` in the root folder and set your own database password, your own random `JWT_SECRET` (at least 32 characters) and your own `SSL_KEYSTORE_PASSWORD` (at least 6 characters). The `.env` file is never committed.
3. Create the HTTPS certificate (once per computer). From `backend/`, on Windows:
   ```powershell
   .\ssl\generar-certificado.ps1
   ```
   or by hand, with the same password as `SSL_KEYSTORE_PASSWORD`:
   ```bash
   keytool -genkeypair -alias vulnfollowup -keyalg RSA -keysize 2048 -storetype PKCS12 -keystore ssl/vulnfollowup.p12 -validity 365 -dname "CN=localhost, OU=VulnFollowUp, O=DAM, C=ES" -ext "SAN=dns:localhost,ip:127.0.0.1"
   ```
4. Start the database: `docker compose up -d` and wait until `docker compose ps` shows `healthy`.
5. Run the backend from `backend/`: `./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`) or from IntelliJ (`BackendApplication`, working directory `backend/`).
6. Check that the service is running: https://localhost:8443/actuator/health returns `{"status":"UP"}`.
7. API documentation (Swagger UI): https://localhost:8443/swagger-ui/index.html. The API contract is `docs/api/openapi.yaml`.

### SSL / HTTPS

The API only answers over HTTPS (port `8443`); plain HTTP requests are rejected. The certificate is **self-signed** and only for development, so browsers and tools warn about it:

- Browser: accept the warning for `localhost`.
- `curl`: add `-k` (`--insecure`).
- Postman: turn off *Settings > General > SSL certificate verification*.
- Web client (`frontend/`): Vite proxies `/api` to `https://localhost:8443` (`secure: false` for the self-signed dev certificate). Backend CORS also allows `http://localhost:5173`.
- Android emulator: the host computer is `https://10.0.2.2:8443` (`10.0.2.2` is already included in the certificate's alternative names; install `backend/ssl/vulnfollowup.cer` as a user CA on the emulator if testing over HTTPS).

How it is configured: `server.ssl.*` in `backend/src/main/resources/application.yml` reads the keystore `backend/ssl/vulnfollowup.p12` (PKCS12). The keystore password comes from `SSL_KEYSTORE_PASSWORD` in `.env`. The `.p12` file and `.env` are in `.gitignore`: **never commit them**. To run without HTTPS on a computer that has no certificate (development only) set `SSL_ENABLED=false`; the API is then served over plain HTTP.

### Web client (`frontend/`)

From `frontend/` (with Node.js 20+ and the backend running on `https://localhost:8443`):

```bash
npm install
npm run dev
```

Open http://localhost:5173. By default `api.ts` sends requests to `/api`, which Vite forwards to `https://localhost:8443` (to point directly to another URL, set `VITE_API_URL`, e.g. `https://localhost:8443/api`).

### Android (`android-app/`)

Open `android-app/` in Android Studio, let Gradle sync, select a device and run the `app` configuration. In `debug`, `API_BASE_URL` points to `https://10.0.2.2:8443/` and `network_security_config.xml` trusts user-installed certificates for `10.0.2.2`. You can also enter the built-in debug demo mode without a backend.

On Windows, from `android-app/`:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
.\gradlew.bat :app:connectedDebugAndroidTest
```

The second command requires a running emulator or connected device. Local SDK paths belong in `android-app/local.properties`, which is ignored by Git. See [Android setup](android-app/README.md) and [C01 validation evidence](docs/evidencias/C01/README.md).

## Configuration

All settings are read from environment variables (`.env` file). No real passwords are stored in the repository.

| Variable | Description | Example |
|---|---|---|
| `DB_HOST` | Database host | `localhost` |
| `DB_PORT` | Database port on your computer (use `5433` if you already have PostgreSQL installed on `5432`) | `5433` |
| `DB_NAME` | Database name | `vulnfollowup` |
| `DB_USER` | Database user | `vulnfollowup` |
| `DB_PASSWORD` | Database password | *(your own)* |
| `SERVER_PORT` | Port of the REST API (HTTPS) | `8443` |
| `JWT_SECRET` | Secret used to sign the login tokens (JWT). At least 32 characters, random, and different on every computer. The backend refuses to start if it is shorter. Never commit it. | *(your own)* |
| `SSL_KEYSTORE_PASSWORD` | Password of the HTTPS keystore `backend/ssl/vulnfollowup.p12` | *(your own)* |
| `SSL_ENABLED` | Optional. `false` serves plain HTTP (development only). Default `true`. | `true` |
| `SSL_KEYSTORE` | Optional. Location of the keystore. Default `file:./ssl/vulnfollowup.p12` (relative to `backend/`). | `file:./ssl/vulnfollowup.p12` |
| `APP_SEED` | Optional. `true` loads the test providers, assets and vulnerabilities from `data/` when the database has no vulnerabilities (paths are in `application.yml`, `app.seed.*`). Default `false`. | `true` |

The database schema is created by Flyway migrations (`backend/src/main/resources/db/migration`). Hibernate only validates it (`ddl-auto: validate`). `app.import.threads` (default `2`) is the number of threads that process imports in the background.

### Database scripts

`database/schema.sql` is a copy of the whole schema and `database/data.sql` contains the test users, providers, assets and the 23 test vulnerabilities. They are for creating the database by hand (`psql -f database/schema.sql -f database/data.sql` on an empty database); the application itself uses Flyway and does not run them.

## Usage

### Log in

Most endpoints need a token. Log in to get one (it lasts 1 hour) and send it in every request as `Authorization: Bearer <token>`:

```bash
curl -k -X POST https://localhost:8443/api/auth/login -H "Content-Type: application/json" -d '{"username":"analyst1","password":"<password from the table below>"}'
```

In Swagger UI: call `POST /api/auth/login`, copy the `token` from the response, press **Authorize**, paste it and try `GET /api/auth/me`.

Public endpoints (no token): the login, Swagger (`/swagger-ui/**`, `/v3/api-docs/**`, `/openapi.yaml`) and `/actuator/health`.

| Role | Can do |
|---|---|
| `VIEWER` | Read only |
| `ANALYST` | Read, create and edit assets and vulnerabilities |
| `ADMIN` | Everything, including ICT providers and imports |

Without a valid token the API answers `401`; with a valid token but a role that cannot do the action it answers `403`. Both use the `ErrorResponse` format of the API contract.

### Import vulnerabilities from a JSON file (ADMIN)

`POST /api/imports` (multipart, field `file`) answers `202 Accepted` with the job in state `PENDIENTE` and a `Location` header: the file is processed in the background. Check the result with `GET /api/imports/{id}` until the status is `COMPLETADA` or `FALLIDA`. Every record is validated first and then all of them are saved in one transaction: if any record is wrong nothing is saved and the job ends `FALLIDA` with the list of errors (`Registro 7: …`). `GET /api/imports/stats` returns the counters of all imports (in progress, completed, failed, records imported). Example files: `data/vulnerabilidades-ok.json` (23 records) and `data/vulnerabilidades-error.json` (7 wrong records, for the rollback demo).

```bash
curl -k -X POST https://localhost:8443/api/imports -H "Authorization: Bearer <admin token>" -F "file=@data/vulnerabilidades-error.json"
curl -k https://localhost:8443/api/imports/1 -H "Authorization: Bearer <admin token>"
```

## Tests

### Automated tests (JUnit)

With the database running: `./mvnw test` from `backend/` (168 tests: controllers with MockMvc, security, CVSS validator, import, and the concurrency test of the shared counters).

### Postman

`backend/tests/` contains the API test collection and its environment:

- `VulnFollowUp.postman_collection.json`: requests with tests for authentication, assets, vulnerabilities, providers, dashboard, background import and security (401/403).
- `VulnFollowUp.postman_environment.json`: `baseUrl` (`https://localhost:8443`) and the test users.

How to use it: import both files in Postman, select the environment *VulnFollowUp - Local*, type the passwords of the test users (table below) in the environment variables `adminPassword`, `analystPassword` and `viewerPassword`, turn off SSL certificate verification (see *SSL / HTTPS*), start the backend and run the collection with the Collection Runner. In the *Importación* folder select `data/vulnerabilidades-error.json` in the `file` field of the first request if Postman does not find it.

## Test data

The folder `data/` holds the JSON files used by the initial load (`APP_SEED=true`) and by the manual import tests: `proveedores.json`, `activos.json`, `vulnerabilidades-ok.json` and `vulnerabilidades-error.json`.

## Test users

These users are created by the migration `V2__usuarios_de_prueba.sql` (only the BCrypt hash is stored in the database). **For development only: never use these passwords in a real environment.**

| Username | Role | Password |
|---|---|---|
| `admin1` | `ADMIN` | `CFmpqf9LL3JZxd` |
| `analyst1` | `ANALYST` | `mTbKBzgbvcKkNB` |
| `viewer1` | `VIEWER` | `KL2Z4YNLVk4fLQ` |

## Project structure

```
vulnfollowup/
├── backend/                 Spring Boot REST API (Maven)
│   ├── src/main/java/com/vulnfollowup/   controller, service, repository, domain, dto, security, config…
│   ├── src/main/resources/               application.yml and Flyway migrations (db/migration)
│   ├── src/test/java/                    JUnit tests
│   ├── ssl/                              HTTPS certificate script (the .p12 is not committed)
│   └── tests/                            Postman collection and environment
├── data/                    Test data (JSON) for the initial load and the import
├── database/                schema.sql and data.sql (reference copy of the database)
├── docs/                    API contract (api/), data model, decisions, sustainability, SGE evidence, technical sheet
├── android-app/             Android client (Kotlin + Jetpack Compose)
├── frontend/                Web client (React + TypeScript + Vite)
├── desktop-client/          Reserved placeholder directory
├── docker-compose.yml       PostgreSQL 17
├── .env.example             Template of the environment variables
└── README.md
```

## UI/UX Design & Prototypes

The interface design (wireframes v1 and style guide) is in Figma: [VulnFollowUp - Wireframes v1 - Guía de estilo](https://www.figma.com/design/d6ihvDIIHMm8H0CgHEMnnD/VulnFollowUp---Wireframes-v1---Gu%C3%ADa-de-estilo?node-id=1-2&t=oVh7ieWAhy3YASUu-1).

A static backup of the wireframes (PNG export) is in [`docs/ui/`](docs/ui/), so it can be checked without access to Figma.

The clients (web and Android) consume the REST API described in `docs/api/openapi.yaml`. What each role may do is defined by the API (see *Usage*); a client may hide the actions a role cannot perform, but the permission is always checked by the backend.

## Authors

Jacobo González Hernández, Lucas and Alex — 2nd year DAM.
