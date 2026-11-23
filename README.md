# VulnFollowUp

Internal platform to manage and prioritise vulnerabilities. Intermodular project, 2nd year DAM (2026-2027).

> Work in progress. This README will be completed during the project.

## Description

## Architecture

## Requirements

- Java 21 or newer (the project compiles for Java 21)
- Docker Desktop (runs the PostgreSQL 17 database)
- IntelliJ IDEA or Maven 3.9 (the Maven Wrapper `mvnw` is included)

## Installation

1. Clone the repository.
2. Copy `.env.example` to `.env` in the root folder and set your own database password and your own random `JWT_SECRET` (at least 32 characters). The `.env` file is never committed.
3. Start the database: `docker compose up -d` and wait until `docker compose ps` shows `healthy`.
4. Run the backend from `backend/`: `./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`) or from IntelliJ (`BackendApplication`).
5. Check that the service is running: http://localhost:8080/actuator/health returns `{"status":"UP"}`.
6. API documentation (Swagger UI): http://localhost:8080/swagger-ui/index.html. The API contract is `docs/api/openapi.yaml`.

## Configuration

All settings are read from environment variables (`.env` file). No real passwords are stored in the repository.

| Variable | Description | Example |
|---|---|---|
| `DB_HOST` | Database host | `localhost` |
| `DB_PORT` | Database port on your computer (use `5433` if you already have PostgreSQL installed on `5432`) | `5433` |
| `DB_NAME` | Database name | `vulnfollowup` |
| `DB_USER` | Database user | `vulnfollowup` |
| `DB_PASSWORD` | Database password | *(your own)* |
| `SERVER_PORT` | Port of the REST API | `8080` |
| `JWT_SECRET` | Secret used to sign the login tokens (JWT). At least 32 characters, random, and different on every computer. The backend refuses to start if it is shorter. Never commit it. | *(your own)* |
| `APP_SEED` | Optional. `true` loads the test providers, assets and vulnerabilities from `backend/src/main/resources/seed/` when the database has no vulnerabilities (paths are in `application.yml`, `app.seed.*`). Default `false`. | `true` |

The database schema is created by Flyway migrations (`backend/src/main/resources/db/migration`). Hibernate only validates it (`ddl-auto: validate`).

## Usage

### Log in

Most endpoints need a token. Log in to get one (it lasts 1 hour) and send it in every request as `Authorization: Bearer <token>`:

```bash
curl -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" -d '{"username":"analyst1","password":"<password from the table below>"}'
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

`POST /api/imports` (multipart, field `file`) validates every record first and then saves them all in one transaction. If any record is wrong nothing is saved and the job ends `FALLIDA` with the list of errors (`Registro 7: …`). Check the result with `GET /api/imports/{id}`. Example files: `backend/src/main/resources/seed/vulnerabilidades-ok.json` (23 records) and `vulnerabilidades-error.json` (7 wrong records, for the rollback demo).

```bash
curl -X POST http://localhost:8080/api/imports -H "Authorization: Bearer <admin token>" -F "file=@backend/src/main/resources/seed/vulnerabilidades-error.json"
```

## Test users

These users are created by the migration `V2__usuarios_de_prueba.sql` (only the BCrypt hash is stored in the database). **For development only: never use these passwords in a real environment.**

| Username | Role | Password |
|---|---|---|
| `admin1` | `ADMIN` | `CFmpqf9LL3JZxd` |
| `analyst1` | `ANALYST` | `mTbKBzgbvcKkNB` |
| `viewer1` | `VIEWER` | `KL2Z4YNLVk4fLQ` |

## Project structure

## Authors
