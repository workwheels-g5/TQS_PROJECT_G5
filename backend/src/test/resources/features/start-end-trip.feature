@SCRUM-31
Feature: Start and end a trip
  As an employee, I want to start a trip (with or without reservation) and end it at a hub.

  Background:
    Given an available scooter at hub "Armazém A" with 80 % battery

  Scenario: Safety checklist is mandatory
    When I start a trip without confirming the checklist
    Then the trip does not start

  Scenario: End at a full hub
    Given the destination hub is full
    When I try to end the trip
    Then I see the nearest hubs with free space

  Scenario: Outside operating hours
    Given it is 20:30
    When I try to start a trip
    Then it is rejected

  Scenario: Start a trip and end it at a hub with free space
    When I start a trip confirming the checklist
    And I end the trip at hub "Produção"
    Then the scooter is AVAILABLE at hub "Produção"
