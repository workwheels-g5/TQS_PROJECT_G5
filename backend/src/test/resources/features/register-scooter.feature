@SCRUM-27
Feature: Register scooters at a hub
  As an operator, I want to register scooters so they become available in the service.

  Scenario: Register a scooter at a hub with free space
    Given hub "Armazém A" with capacity 8 and 7 scooters
    When I register scooter "SC-020" at that hub
    Then the scooter is AVAILABLE at the hub

  Scenario: Full hub
    Given hub "Armazém A" with capacity 8 and 8 scooters
    When I try to register another scooter there
    Then it is rejected with reason "hub full"
