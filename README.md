# Task/Todo Manager API

REST API for managing tasks, built for AIT 725 Case Study in Software Engineering (Towson University).

**Stack:** Java 17, Spring Boot 3.3.4, Spring Data JPA/Hibernate, Bean Validation, MySQL 8 (Docker), Maven, springdoc OpenAPI (Swagger), JUnit 5 + Mockito.

## Features
- **Task CRUD**: create, list, get, update and delete tasks (title, description, status, due date).
- **Filtering**: `GET /tasks?status=TODO&dueBefore=2026-12-31&dueAfter=2026-01-01&overdue=true`
- **Mark complete**: `PATCH /tasks/{id}/complete`
- **Source-to-target sync** with per-record validation and bad-record handling. Each run is logged as `SUCCESS`, `PARTIAL_SUCCESS` or `ERROR`, with error codes (SYNC-001, SYNC-002, SYNC-100..105, SYNC-199).
- **Status front end**: a dashboard showing API/database health and sync run history.
- **Error handling**: global exception handler returns clear 400 / 404 / 422 messages.

## Architecture
`controller` -> `service` -> `repository` -> `entity`, with `dto` objects and a global exception handler. Package: `com.towson.tasktodo`.

## Run locally
Prerequisites: Java 17, Maven, Docker Desktop.

1. Start MySQL: `docker compose up -d` (container `tasktodo-mysql`, database `tasktodo_dev`). Wait until it is healthy.
2. Start the API: `mvn spring-boot:run -Dspring-boot.run.profiles=local`
3. Open:
   - Swagger UI: http://localhost:8080/swagger-ui/index.html
   - Status dashboard: http://localhost:8080/dashboard.html
   - Tasks: http://localhost:8080/tasks

## Example requests

    curl -i -X POST http://localhost:8080/tasks -H "Content-Type: application/json" -d '{"title":"Test task","description":"demo","status":"TODO","dueDate":"2026-10-01"}'
    curl -i "http://localhost:8080/tasks?status=TODO"
    curl -i -X PATCH http://localhost:8080/tasks/1/complete
    curl -i http://localhost:8080/sync/logs

A blank title returns `400` with `title: title is required`; an unknown id returns `404`.

## Tests
`mvn test` runs 24 unit and integration tests (service, controller and sync logic). Latest run: 24 passed, 0 failures.

System tests are documented in the Sprint 3 test plan.

## Deployment
Target: AWS Elastic Beanstalk (Java 17) with Amazon RDS for MySQL. Database settings are supplied as environment variables rather than stored in the repository.

## Author
Aravind Shyamanapally, advisor Jeffrey Tirschman.
