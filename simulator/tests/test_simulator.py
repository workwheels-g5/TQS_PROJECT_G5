import json
import unittest

from datetime import datetime
from unittest.mock import Mock, patch
from simulator import connect_to_broker, run_simulation, main

from simulator import (
    Vehicle,
    create_fleet,
    current_timestamp,
    update_vehicle,
    build_telemetry,
    build_fault_event,
    publish_message,
    publish_telemetry,
    publish_fault,
)


class FleetTest(unittest.TestCase):

    def test_create_fleet_contains_three_vehicles(self):
        fleet = create_fleet()

        self.assertEqual(len(fleet), 3)

    def test_vehicle_codes_are_unique(self):
        fleet = create_fleet()
        codes = [vehicle.code for vehicle in fleet]

        self.assertEqual(len(codes), len(set(codes)))

    def test_initial_battery_levels_are_valid(self):
        for vehicle in create_fleet():
            self.assertTrue(0 <= vehicle.battery_level <= 100)


class VehicleTest(unittest.TestCase):

    def setUp(self):
        self.vehicle = Vehicle(
            code="SC-001",
            hub_code="WH-A",
            latitude=40.6301,
            longitude=-8.6577,
            battery_level=85,
        )

    def test_vehicle_without_battery_cannot_move(self):
        self.vehicle.battery_level = 0
        self.vehicle.locked = False
        self.vehicle.speed_kmh = 10.0

        update_vehicle(self.vehicle)

        self.assertTrue(self.vehicle.locked)
        self.assertEqual(self.vehicle.speed_kmh, 0.0)

    @patch("simulator.random.choice", return_value=True)
    def test_locked_vehicle_has_zero_speed(self, mock_choice):
        update_vehicle(self.vehicle)

        self.assertTrue(self.vehicle.locked)
        self.assertEqual(self.vehicle.speed_kmh, 0.0)

    @patch("simulator.random.choice", return_value=False)
    def test_moving_vehicle_consumes_battery(self, mock_choice):
        update_vehicle(self.vehicle)

        self.assertEqual(self.vehicle.battery_level, 84)

    @patch("simulator.random.choice", return_value=False)
    def test_moving_vehicle_respects_speed_limit(self, mock_choice):
        update_vehicle(self.vehicle)

        self.assertTrue(0 < self.vehicle.speed_kmh <= 25)

    @patch("simulator.random.choice", return_value=False)
    def test_vehicle_stops_when_battery_reaches_zero(self, mock_choice):
        self.vehicle.battery_level = 1

        update_vehicle(self.vehicle)

        self.assertEqual(self.vehicle.battery_level, 0)
        self.assertTrue(self.vehicle.locked)
        self.assertEqual(self.vehicle.speed_kmh, 0.0)


    @patch("simulator.random.choice", return_value=True)
    def test_locked_vehicle_recharges_battery(self, mock_choice):
        update_vehicle(self.vehicle)

        self.assertEqual(self.vehicle.battery_level, 87)

    @patch("simulator.random.choice", return_value=True)
    def test_battery_does_not_exceed_100(self, mock_choice):
        self.vehicle.battery_level = 99

        update_vehicle(self.vehicle)

        self.assertEqual(self.vehicle.battery_level, 100)

    def test_empty_battery_can_recharge(self):
        self.vehicle.battery_level = 0

        update_vehicle(self.vehicle)

        self.assertEqual(self.vehicle.battery_level, 2)


class PayloadTest(unittest.TestCase):

    def setUp(self):
        self.vehicle = Vehicle(
            "SC-001",
            "WH-A",
            40.6301,
            -8.6577,
            85,
        )

    def test_timestamp_uses_utc(self):
        timestamp = current_timestamp()

        self.assertTrue(timestamp.endswith("Z"))
        datetime.fromisoformat(timestamp.replace("Z", "+00:00"))

    def test_telemetry_contains_required_fields(self):
        payload = build_telemetry(self.vehicle)

        expected_fields = {
            "vehicleCode",
            "timestamp",
            "batteryLevel",
            "hubCode",
            "position",
            "locked",
            "speedKmh",
        }

        self.assertEqual(set(payload.keys()), expected_fields)

    def test_telemetry_contains_correct_vehicle_data(self):
        payload = build_telemetry(self.vehicle)

        self.assertEqual(payload["vehicleCode"], "SC-001")
        self.assertEqual(payload["hubCode"], "WH-A")
        self.assertEqual(payload["batteryLevel"], 85)
        self.assertTrue(payload["locked"])
        self.assertEqual(payload["speedKmh"], 0.0)

    def test_telemetry_contains_position(self):
        payload = build_telemetry(self.vehicle)

        self.assertEqual(payload["position"]["lat"], 40.6301)
        self.assertEqual(payload["position"]["lon"], -8.6577)

    def test_fault_event_matches_mqtt_contract(self):
        payload = build_fault_event(self.vehicle)

        self.assertEqual(
            set(payload.keys()),
            {"vehicleCode", "timestamp", "type", "code"},
        )
        self.assertEqual(payload["vehicleCode"], "SC-001")
        self.assertEqual(payload["type"], "FAULT")
        self.assertEqual(payload["code"], "BRAKE_SENSOR")


class MqttPublicationTest(unittest.TestCase):

    def setUp(self):
        self.client = Mock()
        self.result = self.client.publish.return_value
        self.result.is_published.return_value = True

        self.vehicle = Vehicle(
            "SC-001",
            "WH-A",
            40.6301,
            -8.6577,
        )

    def test_publish_message_uses_qos_one(self):
        topic = "workwheels/test"
        payload = {"value": 10}

        publish_message(self.client, topic, payload)

        self.client.publish.assert_called_once_with(
            topic,
            json.dumps(payload),
            qos=1,
        )

        self.result.wait_for_publish.assert_called_once_with(
            timeout=10
        )

    def test_publish_message_raises_error_on_failure(self):
        self.result.is_published.return_value = False

        with self.assertRaises(RuntimeError):
            publish_message(
                self.client,
                "workwheels/test",
                {"value": 10},
            )

    def test_telemetry_is_published_to_correct_topic(self):
        publish_telemetry(self.client, self.vehicle)

        args, kwargs = self.client.publish.call_args

        self.assertEqual(
            args[0],
            "workwheels/vehicles/SC-001/telemetry",
        )
        self.assertEqual(kwargs["qos"], 1)

        payload = json.loads(args[1])
        self.assertEqual(payload["vehicleCode"], "SC-001")

    def test_fault_is_published_to_correct_topic(self):
        publish_fault(self.client, self.vehicle)

        args, kwargs = self.client.publish.call_args

        self.assertEqual(
            args[0],
            "workwheels/vehicles/SC-001/events",
        )
        self.assertEqual(kwargs["qos"], 1)

        payload = json.loads(args[1])
        self.assertEqual(payload["type"], "FAULT")

    
class BrokerConnectionTest(unittest.TestCase):

    def test_invalid_broker_url(self):
        with self.assertRaises(ValueError):
            connect_to_broker("invalid-url")

    @patch("simulator.mqtt.Client")
    def test_successful_broker_connection(self, mock_client):
        client = mock_client.return_value

        result = connect_to_broker("tcp://broker:1883")

        client.connect.assert_called_once_with(
            "broker", 1883, keepalive=60
        )
        client.loop_start.assert_called_once()
        self.assertIs(result, client)

    @patch("simulator.time.sleep")
    @patch("simulator.mqtt.Client")
    def test_connection_retries_on_failure(
        self, mock_client, mock_sleep
    ):
        client = mock_client.return_value
        client.connect.side_effect = [
            OSError("Broker unavailable"),
            None,
        ]

        result = connect_to_broker("tcp://broker:1883")

        self.assertEqual(client.connect.call_count, 2)
        mock_sleep.assert_called_once_with(5)
        self.assertIs(result, client)


class SimulationTest(unittest.TestCase):

    @patch("simulator.time.sleep", side_effect=KeyboardInterrupt)
    @patch("simulator.random.random", return_value=0.0)
    @patch("simulator.publish_fault")
    @patch("simulator.publish_telemetry")
    def test_simulation_publishes_fault(
        self, mock_telemetry, mock_fault,
        mock_random, mock_sleep
    ):
        client = Mock()
        fleet = create_fleet()

        with self.assertRaises(KeyboardInterrupt):
            run_simulation(client, fleet, 5, 1.0)

        self.assertEqual(mock_telemetry.call_count, 3)
        self.assertEqual(mock_fault.call_count, 3)
        mock_sleep.assert_called_once_with(5)

    @patch("simulator.time.sleep", side_effect=KeyboardInterrupt)
    @patch("simulator.random.random", return_value=0.5)
    @patch("simulator.publish_fault")
    @patch("simulator.publish_telemetry")
    def test_simulation_without_faults(
        self, mock_telemetry, mock_fault,
        mock_random, mock_sleep
    ):
        client = Mock()
        fleet = create_fleet()

        with self.assertRaises(KeyboardInterrupt):
            run_simulation(client, fleet, 5, 0.0)

        self.assertEqual(mock_telemetry.call_count, 3)
        mock_fault.assert_not_called()


class MainTest(unittest.TestCase):

    @patch.dict(
        "os.environ",
        {"SIMULATION_INTERVAL": "0"},
        clear=True,
    )
    def test_invalid_simulation_interval(self):
        with self.assertRaises(ValueError):
            main()

    @patch.dict(
        "os.environ",
        {"FAULT_PROBABILITY": "1.5"},
        clear=True,
    )
    def test_invalid_fault_probability(self):
        with self.assertRaises(ValueError):
            main()

    @patch.dict("os.environ", {}, clear=True)
    @patch(
        "simulator.run_simulation",
        side_effect=KeyboardInterrupt,
    )
    @patch("simulator.connect_to_broker")
    def test_main_disconnects_on_shutdown(
        self, mock_connect, mock_simulation
    ):
        client = mock_connect.return_value

        main()

        mock_connect.assert_called_once_with(
            "tcp://localhost:1883"
        )
        mock_simulation.assert_called_once()
        client.disconnect.assert_called_once()
        client.loop_stop.assert_called_once()



if __name__ == "__main__":
    unittest.main()
