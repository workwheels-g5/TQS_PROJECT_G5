@SCRUM-25
Feature: Role-based access control
  As the client company, I want each account to have a role so that only operators can manage the fleet and only the admin can change roles.

  Scenario: An employee cannot use operator endpoints
    Given I am logged in as an employee
    When I register a hub with code "LAB", name "Laboratório" and capacity 6
    Then the hub request is answered with status 403

  Scenario: An operator can register a hub
    Given I am logged in as an operator
    When I register a hub with code "LAB", name "Laboratório" and capacity 6
    Then the hub request is answered with status 201

  Scenario: The admin can change the role of an employee
    Given an employee registered with email "ana@altamar.example" and password "s3cret-pass"
    And I am logged in as an admin
    When I change the role of "ana@altamar.example" to "OPERATOR"
    Then the role change is answered with status 200
    And the account has the role "OPERATOR"
    When "ana@altamar.example" logs in with password "s3cret-pass"
    And I register a hub with code "LAB", name "Laboratório" and capacity 6
    Then the hub request is answered with status 201

  Scenario: Only the admin can change roles
    Given an employee registered with email "ana@altamar.example" and password "s3cret-pass"
    And I am logged in as an operator
    When I change the role of "ana@altamar.example" to "ADMIN"
    Then the role change is answered with status 403
