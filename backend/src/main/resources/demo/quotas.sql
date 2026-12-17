-- SCRUM-52: representative department quotas.

INSERT INTO department_quota (department, max_scooters)
VALUES
    ('Logística', 5),
    ('Produção', 10),
    ('Administração', 8),
    ('Manutenção', 4)
ON CONFLICT DO NOTHING;
