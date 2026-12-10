-- Last telemetry reading of each scooter (SCRUM-34).
ALTER TABLE vehicle
    ADD COLUMN locked            BOOLEAN          NOT NULL DEFAULT TRUE,
    ADD COLUMN latitude          DOUBLE PRECISION,
    ADD COLUMN longitude         DOUBLE PRECISION,
    ADD COLUMN speed_kmh         DOUBLE PRECISION NOT NULL DEFAULT 0 CHECK (speed_kmh >= 0),
    ADD COLUMN last_telemetry_at TIMESTAMP WITH TIME ZONE;
