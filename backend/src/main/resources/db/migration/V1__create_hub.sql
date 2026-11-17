CREATE TABLE hub (
    id       BIGSERIAL PRIMARY KEY,
    code     VARCHAR(32)  NOT NULL UNIQUE,
    name     VARCHAR(255) NOT NULL,
    capacity INTEGER      NOT NULL CHECK (capacity > 0)
);

-- Altamar Industrial campus hubs (fictional client)
INSERT INTO hub (code, name, capacity) VALUES
    ('GATE',  'Portaria',                 10),
    ('ADMIN', 'Edifício Administrativo',  12),
    ('PROD',  'Produção',                 15),
    ('WH-A',  'Armazém A',                 8),
    ('WH-B',  'Armazém B',                 8);
