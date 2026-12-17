-- SCRUM-52: synthetic demonstration fleet.
-- Keep existing scooters and respect hub capacity.

WITH candidates AS (
    SELECT
        'SC-' || lpad(n::text, 3, '0') AS code,
        CASE
            WHEN n IN (1, 2) THEN 'WH-A'
            WHEN n = 3 THEN 'WH-B'
            WHEN n BETWEEN 4 AND 11 THEN 'GATE'
            WHEN n BETWEEN 12 AND 20 THEN 'ADMIN'
            WHEN n BETWEEN 21 AND 31 THEN 'PROD'
            WHEN n BETWEEN 32 AND 35 THEN 'WH-A'
            ELSE 'WH-B'
        END AS hub_code,
        CASE n
            WHEN 1 THEN 85
            WHEN 2 THEN 72
            WHEN 3 THEN 95
            ELSE 30 + (n * 7) % 71
        END AS battery_level
    FROM generate_series(1, 40) AS n
),
pending AS (
    SELECT c.*, h.id AS hub_id,
        ROW_NUMBER() OVER (
            PARTITION BY h.id ORDER BY c.code
        ) AS position,
        h.capacity - (
            SELECT COUNT(*) FROM vehicle v
            WHERE v.hub_id = h.id
        ) AS free_slots
    FROM candidates c
    JOIN hub h ON h.code = c.hub_code
    WHERE NOT EXISTS (
        SELECT 1 FROM vehicle v WHERE v.code = c.code
    )
)
INSERT INTO vehicle (code, hub_id, status, battery_level)
SELECT code, hub_id, 'AVAILABLE', battery_level
FROM pending
WHERE position <= free_slots
ON CONFLICT (code) DO NOTHING;
