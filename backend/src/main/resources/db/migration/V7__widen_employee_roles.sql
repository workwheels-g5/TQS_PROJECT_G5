-- SCRUM-25: an account can be EMPLOYEE, OPERATOR, CLIENT_MANAGER or ADMIN (V6 only allowed EMPLOYEE).
-- employee_role_check is the name PostgreSQL gave to the inline CHECK of V6.
ALTER TABLE employee DROP CONSTRAINT IF EXISTS employee_role_check;
ALTER TABLE employee ADD CONSTRAINT ck_employee_role
    CHECK (role IN ('EMPLOYEE', 'OPERATOR', 'CLIENT_MANAGER', 'ADMIN'));
