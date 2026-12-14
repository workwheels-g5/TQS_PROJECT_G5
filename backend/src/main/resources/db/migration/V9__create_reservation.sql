-- SCRUM-30: reservations (R6, R8) and the maximum number of scooters in use per department (R3).
-- V8 belongs to SCRUM-25 (employee roles).
CREATE TABLE reservation (
    id             BIGSERIAL PRIMARY KEY,
    vehicle_id     BIGINT       NOT NULL REFERENCES vehicle (id),
    employee_email VARCHAR(255) NOT NULL,
    status         VARCHAR(16)  NOT NULL CHECK (status IN ('ACTIVE', 'FULFILLED', 'EXPIRED')),
    reserved_at    TIMESTAMP WITH TIME ZONE NOT NULL,
    expires_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT chk_reservation_window CHECK (expires_at > reserved_at)
);

-- R8: one active reservation per employee; and a scooter has at most one active reservation.
CREATE UNIQUE INDEX uq_reservation_active_employee ON reservation (employee_email) WHERE status = 'ACTIVE';
CREATE UNIQUE INDEX uq_reservation_active_vehicle ON reservation (vehicle_id) WHERE status = 'ACTIVE';

-- A department without a row has no limit. The client manager will edit these in the quotas story (epic SCRUM-13).
CREATE TABLE department_quota (
    id           BIGSERIAL PRIMARY KEY,
    department   VARCHAR(100) NOT NULL,
    max_scooters INTEGER      NOT NULL CHECK (max_scooters >= 0)
);

CREATE UNIQUE INDEX uq_department_quota_department ON department_quota (lower(department));

-- Product Specification, "Quota atingida" scenario: Logística has a limit of 5 scooters.
INSERT INTO department_quota (department, max_scooters) VALUES ('Logística', 5);
