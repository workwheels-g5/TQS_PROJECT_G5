
# Fleet telemetry simulator

Separate service, in its own container, that publishes telemetry for every simulated e-scooter to the MQTT broker.

The backend reads it **only** through the `TelemetryPort` adapter, so the simulator can be replaced without touching business logic.

Implemented for iteration 2 (SCRUM-33 - Minimal fleet simulator).

## Features

- Simulation of three electric scooters.
- Periodic publication of telemetry through MQTT.
- Simulation of battery consumption, recharging, position, lock status and speed.
- Random generation of fault events.
- Configurable publication interval and fault probability.
- Connection retries when the MQTT broker is unavailable.
- Docker Compose integration.

## Simulated fleet

| Vehicle | Hub | Initial battery |
|---------|-----|-----------------|
| SC-001 | WH-A | 85% |
| SC-002 | WH-A | 72% |
| SC-003 | WH-B | 95% |

Locked vehicles remain stationary and recharge by 2 percentage points per cycle, up to 100%. Moving vehicles consume 1 percentage point of battery per cycle and update their position. When the battery reaches zero, the vehicle stops, locks and begins recharging on the next cycle.

## Configuration

The simulator supports the following environment variables:

| Variable | Default | Description |
|----------|---------|-------------|
| MQTT_URL | tcp://localhost:1883 | MQTT broker address |
| SIMULATION_INTERVAL | 5 | Publication interval in seconds |
| FAULT_PROBABILITY | 0.05 | Fault probability per vehicle and simulation cycle |

Docker Compose configures the MQTT broker address as `tcp://broker:1883`.

## Running the simulator

From the repository root, start the MQTT broker and the simulator:

```bash
docker compose up -d --build broker simulator
```

Check the simulator logs:

```bash
docker compose logs -f simulator
```

Stop the simulator:

```bash
docker compose stop simulator
```

## MQTT contract (draft v0)

### Telemetry

Topic: `workwheels/vehicles/{vehicleCode}/telemetry`

QoS: 1

JSON payload:

```json
{
  "vehicleCode": "SC-001",
  "timestamp": "2026-11-20T09:15:00Z",
  "batteryLevel": 64,
  "hubCode": "WH-A",
  "position": {
    "lat": 40.6301,
    "lon": -8.6577
  },
  "locked": true,
  "speedKmh": 0.0
}
```

### Fault events

Topic: `workwheels/vehicles/{vehicleCode}/events`

QoS: 1

JSON payload:

```json
{
  "vehicleCode": "SC-001",
  "timestamp": "2026-11-20T09:16:00Z",
  "type": "FAULT",
  "code": "BRAKE_SENSOR"
}
```

## MQTT verification

Subscribe to telemetry messages:

```bash
docker compose exec broker mosquitto_sub -h localhost -t 'workwheels/vehicles/+/telemetry' -q 1 -v -C 6
```

Subscribe to fault events:

```bash
docker compose exec broker mosquitto_sub -h localhost -t 'workwheels/vehicles/+/events' -q 1 -v -C 1 -W 120
```

Fault events are generated randomly, so their reception time may vary.

## Testing

The unit tests are located in `simulator/tests/test_simulator.py`.

They cover fleet creation, vehicle behaviour, telemetry payloads, fault events, MQTT publication, connection retries and simulator shutdown.

Build the simulator image from the repository root:

```bash
docker build -t workwheels-simulator ./simulator
```

Run the unit tests:

```bash
docker run --rm -v "$PWD/simulator/tests:/app/tests:ro" workwheels-simulator python -m unittest discover -s tests -v
```

Run the tests with code coverage:

```bash
docker run --rm --user root -v "$PWD/simulator/tests:/app/tests:ro" workwheels-simulator sh -c "pip install coverage && coverage run --source=simulator -m unittest discover -s tests -v && coverage report -m --fail-under=80"
```

## Continuous integration

The simulator has a dedicated job in `.github/workflows/ci.yml`.

The job runs the unit tests, checks a minimum line coverage of 80% and builds the simulator Docker image.
