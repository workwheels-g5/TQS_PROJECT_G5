-- SCRUM-30: the employee can cancel a reservation before the trip starts.
ALTER TABLE reservation DROP CONSTRAINT reservation_status_check;
ALTER TABLE reservation ADD CONSTRAINT reservation_status_check
    CHECK (status IN ('ACTIVE', 'FULFILLED', 'EXPIRED', 'CANCELLED'));
