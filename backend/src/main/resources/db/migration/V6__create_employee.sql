-- SCRUM-24: employee accounts. The password is only stored as a BCrypt hash; the email is stored in lower case.
CREATE TABLE employee (
    id            BIGSERIAL PRIMARY KEY,
    name          VARCHAR(255) NOT NULL,
    email         VARCHAR(255) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    department    VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('EMPLOYEE'))
);

CREATE UNIQUE INDEX uq_employee_email ON employee (lower(email));
