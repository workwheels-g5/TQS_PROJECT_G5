-- SCRUM-52: synthetic maintenance history and open tickets.

WITH inserted AS (
    INSERT INTO maintenance_ticket (
        vehicle_id, reason, priority, status,
        opened_at, due_at, closed_at, intervention,
        assigned_to, assigned_at
    )
    SELECT
        v.id, t.reason, t.priority, t.status,
        t.opened_at,
        t.opened_at + CASE
            WHEN t.priority = 'CRITICAL' THEN INTERVAL '4 hours'
            ELSE INTERVAL '24 hours'
        END,
        t.closed_at, t.intervention,
        technician.email,
        CASE WHEN technician.email IS NOT NULL
            THEN t.assigned_at
        END
    FROM (
        VALUES
            ('SC-039', 'Brake failure', 'CRITICAL', 'OPEN',
             TIMESTAMPTZ '2026-12-17 18:00:00+00',
             NULL, NULL,
             TIMESTAMPTZ '2026-12-17 18:15:00+00'),

            ('SC-040', 'Tyre replacement', 'NORMAL', 'OPEN',
             TIMESTAMPTZ '2026-12-16 08:00:00+00',
             NULL, NULL, NULL),

            ('SC-015', 'Battery fault', 'CRITICAL', 'CLOSED',
             TIMESTAMPTZ '2026-12-10 09:00:00+00',
             TIMESTAMPTZ '2026-12-10 11:00:00+00',
             'Battery replaced and tested',
             TIMESTAMPTZ '2026-12-10 09:15:00+00'),

            ('SC-025', 'Worn brake pads', 'NORMAL', 'CLOSED',
             TIMESTAMPTZ '2026-12-12 08:00:00+00',
             TIMESTAMPTZ '2026-12-12 14:00:00+00',
             'Brake pads replaced',
             TIMESTAMPTZ '2026-12-12 08:30:00+00')
    ) AS t(code, reason, priority, status, opened_at,
           closed_at, intervention, assigned_at)
    JOIN vehicle v ON v.code = t.code
    LEFT JOIN employee technician
        ON technician.email = 'demo.operator@altamar.example'
        AND technician.role = 'OPERATOR'
        AND t.assigned_at IS NOT NULL
    WHERE (
        t.status = 'CLOSED'
        OR (v.status = 'AVAILABLE' AND v.hub_id IS NOT NULL)
    )
    AND NOT EXISTS (
        SELECT 1 FROM maintenance_ticket m
        WHERE m.vehicle_id = v.id
          AND m.opened_at = t.opened_at
    )
    ON CONFLICT DO NOTHING
    RETURNING vehicle_id, status
)
UPDATE vehicle v
SET status = 'MAINTENANCE'
FROM inserted i
WHERE v.id = i.vehicle_id
  AND i.status = 'OPEN';
