@SCRUM-29
Feature: See available scooters per hub
  As an employee, I want to see the available scooters at a hub with their battery level.

  @R5
  Scenario: Only usable scooters are listed
    Given hub "Portaria" has scooters with 80% and 15% battery and one in maintenance
    When I check availability at Portaria
    Then I only see the scooter with 80%
