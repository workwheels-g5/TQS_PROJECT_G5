@SCRUM-36
Feature: Open maintenance tickets by SLA deadline
  As an operator, I want the open tickets sorted by the time left to their SLA deadline, with the overdue ones
  flagged, so that the technician first fixes the scooters closest to breaking the SLA (R12).

  Scenario: The most urgent ticket comes first and the overdue one is flagged
    Given scooter "SC-101" reported a "BRAKE_SENSOR" fault at 8:00
    And scooter "SC-102" reported a "BRAKE_SENSOR" fault at 5:00
    And it is 10:00
    When I list the open maintenance tickets
    Then I see the tickets of "SC-102" and "SC-101" in that order
    And only the ticket of "SC-102" is overdue

  Scenario: A ticket becomes overdue after its deadline, not at it
    Given scooter "SC-103" reported a "BRAKE_SENSOR" fault at 6:00
    And it is 10:00
    When I list the open maintenance tickets
    Then the ticket of "SC-103" is not overdue
    When it is 10:01
    And I list the open maintenance tickets
    Then only the ticket of "SC-103" is overdue

  Scenario: Only operators see the tickets
    When an employee lists the open maintenance tickets
    Then the ticket request is refused with status 403
