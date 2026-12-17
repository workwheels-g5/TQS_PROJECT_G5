-- SCRUM-36: an open ticket is assigned to a technician (an OPERATOR account), referenced by email as trips and
-- reservations do. It can be handed to another technician while it is open.
ALTER TABLE maintenance_ticket
    ADD COLUMN assigned_to VARCHAR(255),
    ADD COLUMN assigned_at TIMESTAMP WITH TIME ZONE;

-- Assigned means both who and when.
ALTER TABLE maintenance_ticket
    ADD CONSTRAINT chk_maintenance_assignment
        CHECK ((assigned_to IS NULL) = (assigned_at IS NULL));
