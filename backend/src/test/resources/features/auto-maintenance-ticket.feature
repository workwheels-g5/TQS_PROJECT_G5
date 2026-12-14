@SCRUM-35
Feature: Automatic maintenance tickets

  As an operator, I want maintenance tickets to be created automatically
  so that faulty scooters are removed from service.

  Scenario: Critical battery level
    Given scooter "SC-001" is available
    When its battery level drops to 9 percent
    Then the scooter is in MAINTENANCE
    And an open maintenance ticket exists for the scooter

  Scenario: Fault event received
    Given scooter "SC-001" is available
    When the scooter reports a "BRAKE_SENSOR" fault
    Then the scooter is in MAINTENANCE
    And an open maintenance ticket exists for the scooter

  Scenario: Critical maintenance ticket deadline
    Given scooter "SC-001" is available
    When its battery level drops to 9 percent
    Then the maintenance ticket has a deadline of 4 hours

  Scenario: Prevent duplicate maintenance tickets
    Given scooter "SC-001" is available
    When its battery level drops to 9 percent
    And its battery level drops to 8 percent
    Then the scooter has exactly 1 open maintenance ticket
