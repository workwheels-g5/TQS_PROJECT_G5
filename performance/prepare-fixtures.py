import json
import os
import subprocess
from pathlib import Path
from urllib.request import Request, urlopen
from urllib.error import HTTPError

BASE_URL = "http://localhost:8081"
PASSWORD = os.environ["K6_PASSWORD"]

sql = """
INSERT INTO hub (code, name, capacity)
VALUES ('LOAD-TEST', 'Load Test Hub', 50)
ON CONFLICT (code) DO NOTHING;

INSERT INTO vehicle (code, hub_id, status, battery_level)
SELECT 'SC-' || n, hub.id, 'AVAILABLE', 100
FROM generate_series(900, 949) AS n
CROSS JOIN hub
WHERE hub.code = 'LOAD-TEST'
ON CONFLICT (code) DO NOTHING;

SELECT json_agg(
    json_build_object(
        'email', 'load-' || vehicle.code || '@altamar.example',
        'hubId', hub.id,
        'vehicleId', vehicle.id
    ) ORDER BY vehicle.code
)
FROM vehicle
JOIN hub ON hub.id = vehicle.hub_id
WHERE hub.code = 'LOAD-TEST'
AND vehicle.code BETWEEN 'SC-900' AND 'SC-949'
AND vehicle.status = 'AVAILABLE'
AND vehicle.battery_level >= 20;
"""

result = subprocess.check_output(
    [
        "docker", "compose", "-p", "workwheels-load",
        "exec", "-T", "db",
        "psql", "-U", "workwheels", "-d", "workwheels",
        "-qAt", "-v", "ON_ERROR_STOP=1", "-c", sql
    ],
    text=True
)

fixtures = json.loads(result)

if not fixtures or len(fixtures) != 50:
    raise RuntimeError("Expected 50 available test scooters")

for i, user in enumerate(fixtures, start=1):
    payload = {
        "name": f"Load Test Employee {i}",
        "email": user["email"],
        "password": PASSWORD,
        "department": "Load Testing",
    }

    request = Request(
        f"{BASE_URL}/api/auth/register",
        data=json.dumps(payload).encode(),
        headers={"Content-Type": "application/json"},
        method="POST",
    )

    try:
        with urlopen(request) as response:
            print(f"Employee {i}: created")
    except HTTPError as error:
        if error.code == 409:
            print(f"Employee {i}: already exists")
        else:
            raise

output = Path(__file__).with_name("fixtures.local.json")
output.write_text(json.dumps(fixtures, indent=2))

print(f"Prepared {len(fixtures)} load test fixtures")
