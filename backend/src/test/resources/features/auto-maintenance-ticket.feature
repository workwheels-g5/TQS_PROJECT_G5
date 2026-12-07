@SCRUM-35
Feature: Telemetry opens an automatic maintenance ticket
  As an operator, I want scooters with a critical battery or a reported fault to go to maintenance on their own,
  so a technician fixes them within the SLA (R10, R12).

  Background:
    Given scooter "SC-014" is AVAILABLE at hub "Armazém A"

  Scenario: Critical battery sends the scooter to maintenance
    When telemetry reports battery 9 % for "SC-014" at "2026-12-07T09:00:00Z"
    Then scooter "SC-014" is MAINTENANCE
    And scooter "SC-014" has an open ticket due at "2026-12-07T13:00:00Z"

  Scenario: Battery at the threshold does not open a ticket
    When telemetry reports battery 10 % for "SC-014" at "2026-12-07T09:00:00Z"
    Then scooter "SC-014" is AVAILABLE
    And scooter "SC-014" has 0 open tickets

  Scenario: A FAULT event sends the scooter to maintenance
    When scooter "SC-014" reports a FAULT "BRAKE_SENSOR" at "2026-12-07T09:00:00Z"
    Then scooter "SC-014" is MAINTENANCE
    And scooter "SC-014" has an open ticket due at "2026-12-07T13:00:00Z"

  Scenario: No second ticket while one is open
    Given scooter "SC-014" reports a FAULT "BRAKE_SENSOR" at "2026-12-07T09:00:00Z"
    When telemetry reports battery 5 % for "SC-014" at "2026-12-07T09:01:00Z"
    Then scooter "SC-014" has 1 open tickets
