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
2. Copy `.env.example` to `.env` in the root folder and set your own password. The `.env` file is never committed.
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

The database schema is created by Flyway migrations (`backend/src/main/resources/db/migration`). Hibernate only validates it (`ddl-auto: validate`).

## Usage

## Test users

## Project structure

## Authors
