-- SCRUM-31: trips, and the hub coordinates used to suggest the nearest hubs with free space.
-- V4 is taken by SCRUM-35 (maintenance tickets, PR #38), which is expected to be merged first.

-- Synthetic coordinates on the fictional Altamar campus; hubs registered later may have none.
ALTER TABLE hub
    ADD COLUMN latitude  DOUBLE PRECISION,
    ADD COLUMN longitude DOUBLE PRECISION;

UPDATE hub SET latitude = 40.6280, longitude = -8.6560 WHERE code = 'GATE';
UPDATE hub SET latitude = 40.6290, longitude = -8.6568 WHERE code = 'ADMIN';
UPDATE hub SET latitude = 40.6312, longitude = -8.6600 WHERE code = 'PROD';
UPDATE hub SET latitude = 40.6301, longitude = -8.6577 WHERE code = 'WH-A';
UPDATE hub SET latitude = 40.6310, longitude = -8.6585 WHERE code = 'WH-B';

CREATE TABLE trip (
    id             BIGSERIAL PRIMARY KEY,
    vehicle_id     BIGINT       NOT NULL REFERENCES vehicle (id),
    employee_email VARCHAR(255) NOT NULL,
    start_hub_id   BIGINT       REFERENCES hub (id),
    end_hub_id     BIGINT       REFERENCES hub (id),
    status         VARCHAR(16)  NOT NULL CHECK (status IN ('ACTIVE', 'COMPLETED')),
    started_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    ended_at       TIMESTAMP WITH TIME ZONE,
    CONSTRAINT chk_trip_end CHECK (
        (status = 'ACTIVE' AND ended_at IS NULL AND end_hub_id IS NULL)
        OR (status = 'COMPLETED' AND ended_at IS NOT NULL AND end_hub_id IS NOT NULL))
);

-- R8: one active trip per employee; and a scooter is in at most one active trip.
CREATE UNIQUE INDEX uq_trip_active_employee ON trip (employee_email) WHERE status = 'ACTIVE';
CREATE UNIQUE INDEX uq_trip_active_vehicle ON trip (vehicle_id) WHERE status = 'ACTIVE';
