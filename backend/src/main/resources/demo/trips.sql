-- SCRUM-52: synthetic completed trips.

INSERT INTO trip (
    vehicle_id, employee_email, start_hub_id,
    end_hub_id, status, started_at, ended_at
)
SELECT
    v.id, e.email, origin.id, destination.id,
    'COMPLETED', t.started_at, t.ended_at
FROM (
    VALUES
        ('SC-004', 'demo.logistica@altamar.example', 'WH-A', 'GATE',
         TIMESTAMPTZ '2026-12-07 08:15:00+00', TIMESTAMPTZ '2026-12-07 08:25:00+00'),
        ('SC-012', 'demo.administracao@altamar.example', 'GATE', 'ADMIN',
         TIMESTAMPTZ '2026-12-08 09:00:00+00', TIMESTAMPTZ '2026-12-08 09:08:00+00'),
        ('SC-021', 'demo.producao@altamar.example', 'ADMIN', 'PROD',
         TIMESTAMPTZ '2026-12-09 10:30:00+00', TIMESTAMPTZ '2026-12-09 10:42:00+00'),
        ('SC-032', 'demo.logistica@altamar.example', 'PROD', 'WH-A',
         TIMESTAMPTZ '2026-12-10 14:00:00+00', TIMESTAMPTZ '2026-12-10 14:15:00+00'),
        ('SC-036', 'demo.producao@altamar.example', 'PROD', 'WH-B',
         TIMESTAMPTZ '2026-12-11 11:10:00+00', TIMESTAMPTZ '2026-12-11 11:20:00+00'),
        ('SC-013', 'demo.administracao@altamar.example', 'WH-B', 'ADMIN',
         TIMESTAMPTZ '2026-12-15 16:00:00+00', TIMESTAMPTZ '2026-12-15 16:18:00+00')
) AS t(vehicle_code, email, origin_code, destination_code,
       started_at, ended_at)
JOIN vehicle v ON v.code = t.vehicle_code
JOIN employee e ON e.email = t.email
JOIN hub origin ON origin.code = t.origin_code
JOIN hub destination ON destination.code = t.destination_code
WHERE NOT EXISTS (
    SELECT 1 FROM trip existing
    WHERE existing.vehicle_id = v.id
      AND existing.employee_email = e.email
      AND existing.started_at = t.started_at
);
