@SCRUM-24
Feature: Employee registration and login
  As an employee, I want to register and log in to use the service.

  Scenario: Registration asks for name, company email, password and department
    When I register as "Ana Silva" with email "ana@altamar.example", password "s3cret-pass" and department "HR"
    Then the authentication request is answered with status 201
    And the account shows name "Ana Silva", email "ana@altamar.example" and department "HR"

  Scenario: Only company emails are accepted
    When I register as "Ana Silva" with email "ana@gmail.com", password "s3cret-pass" and department "HR"
    Then the authentication request is answered with status 422
    And the message says "only @altamar.example emails are accepted"

  Scenario: An email can only be registered once
    Given an employee registered with email "ana@altamar.example" and password "s3cret-pass"
    When I register as "Ana Again" with email "Ana@altamar.example", password "another-pass" and department "IT"
    Then the authentication request is answered with status 409
    And the message says "email already registered"

  Scenario: A new account gets the EMPLOYEE role
    When I register as "Ana Silva" with email "ana@altamar.example", password "s3cret-pass" and department "HR"
    Then the account has the role "EMPLOYEE"

  Scenario: Login with the right email and password returns a session token
    Given an employee registered with email "ana@altamar.example" and password "s3cret-pass"
    When I log in with email "ana@altamar.example" and password "s3cret-pass"
    Then the authentication request is answered with status 200
    And I receive a session token

  Scenario: Login with a wrong password shows an error and returns no token
    Given an employee registered with email "ana@altamar.example" and password "s3cret-pass"
    When I log in with email "ana@altamar.example" and password "wrong-password"
    Then the authentication request is answered with status 401
    And the message says "invalid email or password"
    And I receive no session token

  Scenario: Passwords are never stored in plain text
    When I register as "Ana Silva" with email "ana@altamar.example", password "s3cret-pass" and department "HR"
    Then the stored password for "ana@altamar.example" is not "s3cret-pass"
