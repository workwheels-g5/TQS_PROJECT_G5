@SCRUM-19
Feature: List hubs
  As an employee, I want to see the hubs of the campus so I know where to pick up and leave a scooter.

  Scenario: The five Altamar hubs are listed by name
    When I ask for the list of hubs
    Then I see 5 hubs
    And the first hub is "Armazém A" with capacity 8
