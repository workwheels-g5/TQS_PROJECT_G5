# Representative deployment data — SCRUM-52

The demonstration environment loads synthetic data automatically
through the Spring Boot demo profile.

## Initial dataset

| Data | Quantity |
|---|---:|
| Campus hubs | 5 |
| Scooters | 40 |
| Available scooters | 38 |
| Scooters under maintenance | 2 |
| Demo accounts | 6 |
| Departments with quotas | 4 |
| Completed trips | 6 |
| Maintenance tickets | 4 |

The first three scooters match the fleet simulator configuration.
These quantities describe a fresh demonstration database.

## Demo accounts

| Email | Role |
|---|---|
| demo.logistica@altamar.example | EMPLOYEE |
| demo.producao@altamar.example | EMPLOYEE |
| demo.administracao@altamar.example | EMPLOYEE |
| demo.operator@altamar.example | OPERATOR |
| demo.manager@altamar.example | CLIENT_MANAGER |
| demo.admin@altamar.example | ADMIN |

Passwords are supplied through GitHub Actions repository secrets:

- DEMO_EMPLOYEE_PASSWORD
- DEMO_OPERATOR_PASSWORD
- DEMO_MANAGER_PASSWORD
- DEMO_ADMIN_PASSWORD

Each role requires a different password.
Passwords are stored as BCrypt hashes in PostgreSQL.

## Deployment

The production Docker Compose configuration enables the demo
profile on the demonstration VM.

After Flyway applies the database migrations, DemoDataSeeder
loads the representative data.

Repeated executions preserve existing records without creating
duplicates.

Changing a GitHub secret does not reset an existing account's
password. Password rotation must be handled separately.

The profile is disabled during normal development and
automated tests.

## Validation

From the backend directory, run:

    ./mvnw -Dit.test=DemoDataSeederIT verify

Integration tests verify dataset quantities, BCrypt password
hashes, hub capacity, idempotency and profile isolation.

Local validation on 2026-12-17:

- Tests: 2 passed.
- Failures: 0.
- Errors: 0.
- JaCoCo coverage checks: passed.
- Maven build: successful.

Full backend validation:

- 398 unit and component tests passed.
- 158 integration and acceptance tests passed.
- JaCoCo coverage checks passed.
- Docker Compose configuration validated.
- Automatic demo data loading verified locally.
- Backend restart verified without duplicated data.

Deployment verification on the group VM is pending.
