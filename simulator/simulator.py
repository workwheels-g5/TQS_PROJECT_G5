import json
import logging
import os
import random
import time

from dataclasses import dataclass
from datetime import datetime, timezone
from urllib.parse import urlparse

import paho.mqtt.client as mqtt


logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(message)s",
)

logger = logging.getLogger(__name__)


@dataclass
class Vehicle:
    code: str
    hub_code: str
    latitude: float
    longitude: float
    battery_level: int = 100
    locked: bool = True
    speed_kmh: float = 0.0


def current_timestamp() -> str:
    return datetime.now(timezone.utc).isoformat(
        timespec="seconds"
    ).replace("+00:00", "Z")


def create_fleet() -> list[Vehicle]:
    return [
        Vehicle("SC-001", "WH-A", 40.6301, -8.6577, 85),
        Vehicle("SC-002", "WH-A", 40.6302, -8.6578, 72),
        Vehicle("SC-003", "WH-B", 40.6310, -8.6585, 95),
    ]


def update_vehicle(vehicle: Vehicle) -> None:
    if vehicle.battery_level == 0:
        vehicle.locked = True
    else:
        vehicle.locked = random.choice([True, False])

    if vehicle.locked:
        vehicle.speed_kmh = 0.0
        vehicle.battery_level = min(100, vehicle.battery_level + 2)
    else:
        vehicle.speed_kmh = round(random.uniform(1, 25), 1)
        vehicle.battery_level = max(0, vehicle.battery_level - 1)
        vehicle.latitude += random.uniform(-0.0001, 0.0001)
        vehicle.longitude += random.uniform(-0.0001, 0.0001)

        if vehicle.battery_level == 0:
            vehicle.locked = True
            vehicle.speed_kmh = 0.0


def build_telemetry(vehicle: Vehicle) -> dict:
    return {
        "vehicleCode": vehicle.code,
        "timestamp": current_timestamp(),
        "batteryLevel": vehicle.battery_level,
        "hubCode": vehicle.hub_code,
        "position": {
            "lat": round(vehicle.latitude, 6),
            "lon": round(vehicle.longitude, 6),
        },
        "locked": vehicle.locked,
        "speedKmh": vehicle.speed_kmh,
    }


def build_fault_event(vehicle: Vehicle) -> dict:
    return {
        "vehicleCode": vehicle.code,
        "timestamp": current_timestamp(),
        "type": "FAULT",
        "code": "BRAKE_SENSOR",
    }


def publish_message(
    client: mqtt.Client,
    topic: str,
    payload: dict,
) -> None:
    result = client.publish(
        topic,
        json.dumps(payload),
        qos=1,
    )

    result.wait_for_publish(timeout=10)

    if not result.is_published():
        raise RuntimeError(f"MQTT publication failed: {topic}")

    logger.info("Published message to %s", topic)


def publish_telemetry(
    client: mqtt.Client,
    vehicle: Vehicle,
) -> None:
    topic = f"workwheels/vehicles/{vehicle.code}/telemetry"

    publish_message(client, topic, build_telemetry(vehicle))


def publish_fault(
    client: mqtt.Client,
    vehicle: Vehicle,
) -> None:
    topic = f"workwheels/vehicles/{vehicle.code}/events"

    publish_message(client, topic, build_fault_event(vehicle))


def connect_to_broker(mqtt_url: str) -> mqtt.Client:
    broker = urlparse(mqtt_url)

    if not broker.hostname:
        raise ValueError("Invalid MQTT broker URL")

    client = mqtt.Client(
        mqtt.CallbackAPIVersion.VERSION2,
        client_id="workwheels-simulator",
    )

    while True:
        try:
            client.connect(
                broker.hostname,
                broker.port or 1883,
                keepalive=60,
            )
            client.loop_start()

            logger.info("MQTT connection initiated")
            return client

        except OSError as error:
            logger.warning(
                "Broker unavailable: %s. Retrying in 5 seconds.",
                error,
            )
            time.sleep(5)


def run_simulation(
    client: mqtt.Client,
    fleet: list[Vehicle],
    interval: float,
    fault_probability: float,
) -> None:
    while True:
        for vehicle in fleet:
            update_vehicle(vehicle)
            publish_telemetry(client, vehicle)

            if random.random() < fault_probability:
                publish_fault(client, vehicle)

        time.sleep(interval)


def main() -> None:
    mqtt_url = os.getenv("MQTT_URL", "tcp://localhost:1883")
    interval = float(os.getenv("SIMULATION_INTERVAL", "5"))
    fault_probability = float(
        os.getenv("FAULT_PROBABILITY", "0.05")
    )

    if interval <= 0:
        raise ValueError("Simulation interval must be positive")

    if not 0 <= fault_probability <= 1:
        raise ValueError("Fault probability must be between 0 and 1")

    fleet = create_fleet()
    client = connect_to_broker(mqtt_url)

    try:
        run_simulation(
            client,
            fleet,
            interval,
            fault_probability,
        )
    except KeyboardInterrupt:
        logger.info("Simulator stopped")
    finally:
        client.disconnect()
        client.loop_stop()


if __name__ == "__main__":
    main()
