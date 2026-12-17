@SCRUM-37
Feature: Technician closes a ticket and returns the scooter to the fleet
  As a technician, I want to close a ticket with the intervention I made, so that the scooter is back in the
  fleet and its repair time is stored for the KPIs.

  Scenario: Closing a ticket returns the scooter to the fleet
    Given scooter "SC-201" reported a "BRAKE_SENSOR" fault at 9:00
    And it is 10:30
    When I close its ticket with the intervention "Brake sensor replaced"
    Then the ticket is closed with the intervention "Brake sensor replaced"
    And a repair time of 90 minutes is stored
    And the scooter is AVAILABLE again at hub "WH-A"
    And the ticket is no longer in the list of open tickets

  Scenario: A scooter on a trip keeps its ticket open until the trip ends
    Given scooter "SC-204" reported a "BRAKE_SENSOR" fault at 9:00 during a trip
    When I close its ticket with the intervention "Brake sensor replaced"
    Then the ticket request is refused with status 409 and the reason "scooter still in use"
    And the ticket is still open

  Scenario: A ticket cannot be closed twice
    Given scooter "SC-202" reported a "BRAKE_SENSOR" fault at 9:00
    And its ticket was closed with the intervention "Brake sensor replaced"
    When I close its ticket with the intervention "Battery swapped"
    Then the ticket request is refused with status 409 and the reason "ticket already closed"

  Scenario: Only operators close tickets
    Given scooter "SC-203" reported a "BRAKE_SENSOR" fault at 9:00
    When an employee tries to close its ticket with the intervention "Brake sensor replaced"
    Then the ticket request is refused with status 403
    And the scooter is still in MAINTENANCE
