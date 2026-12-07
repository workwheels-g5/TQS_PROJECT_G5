-- Maintenance tickets (SCRUM-35 opens them from telemetry; SCRUM-36 and SCRUM-37 assign and close them).
CREATE TABLE maintenance_ticket (
    id         BIGSERIAL PRIMARY KEY,
    vehicle_id BIGINT                   NOT NULL REFERENCES vehicle (id),
    priority   VARCHAR(16)              NOT NULL CHECK (priority IN ('NORMAL', 'CRITICAL')),
    status     VARCHAR(16)              NOT NULL CHECK (status IN ('OPEN', 'CLOSED')),
    reason     VARCHAR(64)              NOT NULL,
    opened_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    due_at     TIMESTAMP WITH TIME ZONE NOT NULL
);

-- At most one open ticket per scooter.
CREATE UNIQUE INDEX ux_maintenance_ticket_open ON maintenance_ticket (vehicle_id) WHERE status = 'OPEN';
