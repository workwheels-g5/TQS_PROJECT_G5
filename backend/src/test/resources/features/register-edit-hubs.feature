@SCRUM-26
Feature: Register and edit hubs
  As an operator, I want to register and edit the hubs of the campus so that scooters can be docked and redistributed across them.

  Scenario: The operator registers a new hub
    When I register a hub with code "LAB", name "Laboratório" and capacity 6
    Then the hub request is answered with status 201
    And the list of hubs has "LAB" with capacity 6

  Scenario: Hub codes are unique
    When I register a hub with code "GATE", name "Second gate" and capacity 4
    Then the hub request is answered with status 409

  Scenario: A hub has room for at least one scooter
    When I register a hub with code "LAB", name "Laboratório" and capacity 0
    Then the hub request is answered with status 422

  Scenario: The operator changes the capacity of a hub
    When I change the capacity of hub "WH-A" to 12
    Then the hub request is answered with status 200
    And the list of hubs has "WH-A" with capacity 12
