@SCRUM-192
Feature: Trips use the logged-in employee
  As an employee, I want my trips to be tied to my login so that nobody can start, end or read a trip in my name.

  Background:
    Given an available scooter at hub "Armazém A" with 80 % battery

  Scenario: Trips need a valid token
    When I start a trip without being logged in
    Then the trip request is answered with status 401

  Scenario: The trip belongs to the employee of the token
    When "ana@altamar.example" starts a trip
    Then the trip request is answered with status 201
    And the trip belongs to "ana@altamar.example"

  Scenario: An employee cannot end the trip of another employee
    Given "ana@altamar.example" has started a trip
    When "rui@altamar.example" tries to end that trip
    Then the trip request is answered with status 403
    And the trip is still active

  Scenario: An employee cannot read the trip of another employee, an operator can
    Given "ana@altamar.example" has started a trip
    When "rui@altamar.example" reads that trip
    Then the trip request is answered with status 403
    When the operator "operator@altamar.example" reads that trip
    Then the trip request is answered with status 200
    And the trip belongs to "ana@altamar.example"

  Scenario: The active trip is found again from the backend
    Given "ana@altamar.example" has started a trip
    When "ana@altamar.example" asks for the active trip
    Then the trip request is answered with status 200
    And the trip belongs to "ana@altamar.example"
    When "rui@altamar.example" asks for the active trip
    Then the trip request is answered with status 204
