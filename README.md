# Contact Management System

Cohort 10 — Java Fullstack (Java + ReactJS) assignment for Urwha Nisar.

A web app where users register or log in with email or phone, then manage their own contacts
(create, view, update, delete, search, paginate) and their profile.

## Tech stack

| Layer    | Tech                                                         |
|----------|--------------------------------------------------------------|
| Backend  | Java 21, Spring Boot 3.5, Spring Data JPA / Hibernate, Gradle |
| Database | SQL Server (H2 in SQL Server mode for tests)                  |
| Testing  | JUnit 5, Mockito, Spring Boot Test                            |
| Logging  | Slf4j + Logback                                               |
| API docs | springdoc OpenAPI / Swagger UI                                |
| Frontend | React (Vite) — coming in week 3                               |

## Repository layout

```
backend/    Spring Boot REST API
frontend/   React app (added later)
.github/    PR template (and CI later)
```

Backend packages (`com.tenpearls.contactmanagement`): `config`, `common` (exception, response,
audit, util), `security`, `auth`, `user`, `contact`. Each feature package is split into
`controller`, `service`, `repository`, `entity` and `dto`.

## Running the backend

**Prerequisites:** JDK 21 and a running SQL Server on `localhost:1433`.

1. Create the database:
   ```sql
   CREATE DATABASE contact_management;
   ```
2. Copy `backend/.env.example` to `backend/.env` and fill in your SQL Server login.
   (`.env` is git-ignored. You can also set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` as normal
   environment variables instead.)
3. Start the app from the `backend` folder:
   ```
   ./gradlew bootRun        # Windows: gradlew.bat bootRun
   ```
4. Check it:
   - Health: http://localhost:8080/actuator/health
   - Swagger UI: http://localhost:8080/swagger-ui.html

Logs are written to the console and to `backend/logs/contact-management.log` (rolled daily or at 10 MB).

## Running the tests

```
cd backend
./gradlew test
```

Tests use the `test` profile with an in-memory H2 database, so no SQL Server is needed.

## Branching and PR rules

- `main` is for releases only. `develop` is the integration branch. Nobody commits directly to either.
- Every task gets its own branch from the latest `develop`:
  ```
  git checkout develop
  git pull origin develop
  git checkout -b feature/prNN-short-name     # fix/... for bug fixes
  ```
- One concern per PR, with its own tests, kept under ~400 changed lines.
- Each PR targets `develop`, fills in the PR template and closes its GitHub issue.
- If a feature depends on an unmerged one, branch off that feature and point the PR at it.
  After the parent merges, update from `develop` and re-point the PR at `develop`.
- Delete the branch after it merges.

### Commit messages

[Conventional Commits](https://www.conventionalcommits.org/) style:

```
feat: add registration endpoint
fix: return 404 when contact is missing
test: cover login with wrong password
docs: add setup steps to README
chore: bump Spring Boot version
```
