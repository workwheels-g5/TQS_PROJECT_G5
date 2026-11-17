# Fleet telemetry simulator

Separate service, in its own container, that publishes telemetry for every e-scooter to the MQTT broker.
The backend reads it **only** through the `TelemetryPort` adapter, so the simulator can be replaced without touching business logic.

Planned for iteration 2 (story "Minimal fleet simulator").

## MQTT contract (draft v0)

Topic: `workwheels/vehicles/{vehicleCode}/telemetry` — QoS 1, JSON payload:

```json
{
  "vehicleCode": "SC-001",
  "timestamp": "2026-11-20T09:15:00Z",
  "batteryLevel": 64,
  "hubCode": "WH-A",
  "position": { "lat": 40.6301, "lon": -8.6577 },
  "locked": true,
  "speedKmh": 0.0
}
```

Topic: `workwheels/vehicles/{vehicleCode}/events` — fault events:

```json
{ "vehicleCode": "SC-001", "timestamp": "2026-11-20T09:16:00Z", "type": "FAULT", "code": "BRAKE_SENSOR" }
```
