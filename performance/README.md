# Performance tests — SCRUM-48

## Purpose

This k6 test validates SLO1, SLO2 and SLO3 for the critical flow:
check scooter availability, reserve a scooter, start a trip
and end the trip.

## Local setup

Requirements: Docker Compose, Python 3 and k6.

Run from the repository root:

```bash
docker compose -p workwheels-load up -d db broker
docker compose -p workwheels-load build backend
docker compose -p workwheels-load run --rm -d --no-deps \
  -p 127.0.0.1:8081:8080 backend
```

Wait until the backend is ready.

Set the password for the synthetic test accounts:

```bash
read -r -s -p "Test password: " K6_PASSWORD
echo
export K6_PASSWORD
python3 performance/prepare-fixtures.py
```

Use the original password if the test accounts already exist.
The fixture script does not reset existing account passwords.

Fixtures must only be prepared in the isolated local test database.

## Running the tests

Run during the reservation operating hours
(07:00–19:15, Europe/Lisbon).

Smoke test:

```bash
VUS=1 ITERATIONS=1 k6 run performance/load.js
```

Full load test:

```bash
VUS=50 ITERATIONS=3 k6 run performance/load.js
```

The default configuration is 50 virtual users and 3 iterations
per user. Each user has a dedicated scooter and account.

The process returns a non-zero exit code if any threshold fails.

## SLO thresholds

| Metric | Threshold |
|---|---:|
| Availability latency (p95) | < 300 ms |
| Reservation latency (p95) | < 500 ms |
| Start trip latency (p95) | < 500 ms |
| HTTP failure rate | < 1% |
| Functional checks | 100% |
| Completed iterations | 150 |

## Local results — 2026-12-17

| Metric | Result | Status |
|---|---:|---|
| Availability latency (p95) | 181.55 ms | PASS |
| Reservation latency (p95) | 195.45 ms | PASS |
| Start trip latency (p95) | 160.54 ms | PASS |
| HTTP failure rate | 0% | PASS |
| Functional checks | 900/900 | PASS |
| Completed iterations | 150/150 | PASS |

Total HTTP requests: 650.

Total execution time: 4.3 seconds.

Exit code: 0.

All thresholds passed in the isolated local environment.
These results do not represent production or VM measurements.
SLO4 and SLO5 are outside the scope of this test.
