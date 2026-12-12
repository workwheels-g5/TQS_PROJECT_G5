# WorkWheels — corporate e-scooter fleet-as-a-service

[![CI](https://github.com/workwheels-g5/TQS_PROJECT_G5/actions/workflows/ci.yml/badge.svg)](https://github.com/workwheels-g5/TQS_PROJECT_G5/actions/workflows/ci.yml)

TQS 2026/27 · Group G5

## Project abstract

**WorkWheels** operates a fleet of shared **e-scooters** inside the industrial campus of a client company (the fictional *Altamar Industrial*), so employees can move quickly between offices, production and warehouses. WorkWheels owns the fleet and handles maintenance, batteries and rebalancing between five fixed hubs under an SLA.

Employees ride for free, within per-department quotas. The **client company pays WorkWheels a monthly plan** (Essential / Professional / Enterprise): a contract deposit and the monthly overage are charged through Stripe in test mode. Vehicle state comes from a fleet telemetry simulator over MQTT.

Details: [Product Specification](docs/product-specification/product-specification.md) · [QA Manual](docs/qa-manual/qa-manual.md)

## Project team

| Name | Role |
|---|---|
| Marcelo Junior | Team Coordinator |
| Anderson Tembe | Product Owner |
| Felizardo Xavier | QA Engineer |
| Joao Tomas | DevOps Master |

All members are developers.

## Project bookmarks

| Resource | Link |
|---|---|
| Jira backlog | https://ua-tqs-project-g5.atlassian.net/jira/software/projects/SCRUM/boards/1 |
| API documentation (Swagger UI) | http://deti-tqs-22.ua.pt/api/docs/ui (UA network or VPN) · locally http://localhost:3000/api/docs/ui · OpenAPI JSON at `/api/docs` |
| Static analysis (SonarCloud) | https://sonarcloud.io/dashboard?id=workwheels-g5_TQS_PROJECT_G5 |
| Observability dashboard (Grafana) | http://deti-tqs-22.ua.pt:3001/d/workwheels-slos (UA network or VPN) |
| Deployed application | http://deti-tqs-22.ua.pt (UA network or VPN) |

## Iterations

Each iteration ends with a git tag on the integration branch; its GitHub release holds the two reports (Product Specification and QA Manual) as PDFs at that point. The PDFs are generated with [docs/scripts/build-report-pdfs.sh](docs/scripts/build-report-pdfs.sh).

| Tag | Iteration | Highlights |
|---|---|---|
| [iter1](https://github.com/workwheels-g5/TQS_PROJECT_G5/releases/tag/iter1) | 10–16 Nov | Walking skeleton, CI pipeline, report drafts |
| [iter2](https://github.com/workwheels-g5/TQS_PROJECT_G5/releases/tag/iter2) | 17–23 Nov | Product Owner fix in the specification; the iteration's work was still on feature branches |
| [iter3](https://github.com/workwheels-g5/TQS_PROJECT_G5/releases/tag/iter3) | 24–30 Nov | Same reports as iter2; the iteration's work entered `dev` in iteration 4 |
| [iter4](https://github.com/workwheels-g5/TQS_PROJECT_G5/releases/tag/iter4) | 1–7 Dec | Protected `dev`, SonarCloud gate, CD to the VM, Cucumber, Xray, QA Manual v1, simulator, MQTT adapter, scooter registration |

`iter5`, `v1.0` and `final_v1` are created on `main` with the final release (SCRUM-260).

## Repository layout

```
backend/     Spring Boot 4.1 · Java 21 · PostgreSQL · Flyway
frontend/    React + TypeScript (Vite), served by nginx
simulator/   fleet telemetry simulator (MQTT)
infra/       broker and deployment configuration
docs/        product specification, QA manual, Jira backlog, meetings, presentation, report PDF script
.github/     CI workflow (incl. dependency scan), PR template
AGENTS.md    instructions for AI agents
```

## Running locally

```bash
docker compose up --build        # UI http://localhost:3000 · API http://localhost:8080/api/hubs · Grafana http://localhost:3001
cd backend && ./mvnw verify      # unit + integration tests (needs Docker)
cd frontend && npm test          # frontend component tests (Vitest)
cd e2e && npm ci && npx playwright install chromium && npm test   # E2E against the running stack
```

### First admin

Accounts have one of four roles (`EMPLOYEE`, `OPERATOR`, `CLIENT_MANAGER`, `ADMIN`); new ones are `EMPLOYEE`. There is no seeded admin and no extra secret: register normally, then promote that account once, on the VM:

```bash
docker compose exec db psql -U workwheels -c "UPDATE employee SET role='ADMIN' WHERE email='...';"
```

After that the admin changes other roles with `PATCH /api/admin/employees/{id}/role` (`{"role": "OPERATOR"}`). A new role applies from that person's next login.
