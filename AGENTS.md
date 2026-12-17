# AGENTS.md — instructions for AI agents

Read this before changing anything. It mirrors the team's QA Manual (`docs/qa-manual/qa-manual.md`); if they disagree, the QA Manual wins — flag the mismatch in the PR.

## Project

WorkWheels: corporate e-scooter fleet-as-a-service for a fictional client (Altamar Industrial). Only one vehicle type: e-scooter. Employees ride for free; the client company pays a monthly plan (deposit + overage charged through the payment sandbox). Domain and rules: `docs/product-specification/product-specification.md` (rules R1–R13).

## Layout

| Path | What |
|---|---|
| `backend/` | Spring Boot 4.1, Java 21, Maven. Package `pt.ua.tqs.workwheels`, organised **by feature** (`hub`, `vehicle`, `trip`, ...) |
| `frontend/` | React + TypeScript (Vite) |
| `simulator/` | Fleet telemetry simulator (own container, MQTT) |
| `docker-compose.yml` | Full stack |
| `docs/` | Product Specification, QA Manual, Jira backlog, meetings |

## Commands

```bash
cd backend && ./mvnw test          # unit tests only
cd backend && ./mvnw verify        # unit + integration (*IT, needs Docker) + JaCoCo
cd frontend && npm ci && npm run lint && npm run build
docker compose up --build          # UI :3000, API :8080
```

## Rules

- Work on a branch `feature/SCRUM-<n>-<short-desc>` created from `dev`, and open the PR into `dev`; start every commit message and the PR title with `SCRUM-<n>`.
- Never push to `main` or `dev`, never merge, never approve PRs. A human approves every merge.
- Never commit secrets; never put real personal data in code, fixtures or prompts. Use synthetic data.
- Business logic depends on ports (`TelemetryPort`, `PaymentPort`), never directly on MQTT or Stripe classes.
- Schema changes only through a new Flyway migration (`V<n>__description.sql`); never edit an applied migration. `ddl-auto` stays `validate`.
- Constructor injection; DTOs as Java records; no entity is returned from a controller.

## Tests (definition of done)

- Domain rule → unit test (JUnit 5, Mockito, AssertJ). One behaviour per test, name says the behaviour.
- REST endpoint → `@WebMvcTest` test + `*IT` integration test.
- Persistence/adapters → `*IT` with Testcontainers (PostgreSQL, Mosquitto).
- Story with Gherkin acceptance criteria → Cucumber scenario implementing exactly those steps; do not change the scenario text to make it pass.
- Do not delete or weaken an existing test to make the build pass. If a test seems wrong, say so in the PR.
- The build must pass the coverage gate (`jacoco:check` in `./mvnw verify`: ≥ 80 % of lines and of branches). SonarCloud analyses only the releases on `main`.

## Spec-driven generation (AI4)

When asked to implement a story from its Gherkin scenarios: put the `.feature` file under `backend/src/test/resources/features/`, implement step definitions and production code, open a PR with the story key, and state in the PR body that it was agent-generated and from which spec.

## Review guidelines (AI3)

When asked to review a pull request, check in this order:

1. **Story:** the change meets the acceptance criteria of the Jira story and its `.feature` file; business rules respect their boundary values (e.g. battery 19 % refused, 20 % accepted).
2. **Tests:** the tests required by the table above exist, boundary values are covered, and no test was deleted or weakened.
3. **Architecture:** business logic depends only on ports; code stays in its feature package; controllers return DTOs, never entities; errors use the common problem-detail format.
4. **Data:** new Flyway migrations follow the last number without gaps; applied migrations are not edited; only synthetic data.
5. **Security:** no secrets, tokens or personal data; inputs are validated; new dependencies are justified.
6. **Docs:** the QA Manual, CONTRIBUTING.md or Product Specification are updated when the change affects them.

Report only findings that matter (skip what the linters and SonarQube already catch). For each one give the file and line, the problem, why it matters, a suggested fix, and whether it is **blocking** or **non-blocking**. Never approve or merge.