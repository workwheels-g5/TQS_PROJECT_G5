-- E-scooters of the fleet. hub_id is empty while the scooter is out of a hub (in use, retired).
CREATE TABLE vehicle (
    id            BIGSERIAL PRIMARY KEY,
    code          VARCHAR(32) NOT NULL UNIQUE,
    hub_id        BIGINT REFERENCES hub (id),
    status        VARCHAR(16) NOT NULL
                  CHECK (status IN ('AVAILABLE', 'INACTIVE', 'RESERVED', 'IN_USE', 'MAINTENANCE', 'RETIRED')),
    battery_level INTEGER     NOT NULL DEFAULT 100 CHECK (battery_level BETWEEN 0 AND 100)
);

CREATE INDEX idx_vehicle_hub ON vehicle (hub_id);
