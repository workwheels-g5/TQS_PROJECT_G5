-- SCRUM-37: the technician closes a ticket with the intervention made. The repair time for the KPIs is
-- closed_at - opened_at. V10 is SCRUM-30's (cancelled reservations, reserve screen branch): it must reach main in
-- the same release as this one or earlier, or Flyway will not start on a database that already has V11.
ALTER TABLE maintenance_ticket
    ADD COLUMN closed_at TIMESTAMP WITH TIME ZONE,
    ADD COLUMN intervention VARCHAR(255);

-- Only a closed ticket has closing data, and then both fields. Written without listing the open statuses, so a
-- later status (e.g. assigned to a technician) needs no change here.
ALTER TABLE maintenance_ticket
    ADD CONSTRAINT chk_maintenance_closing
        CHECK (((status = 'CLOSED') = (closed_at IS NOT NULL))
            AND ((closed_at IS NULL) = (intervention IS NULL)));
