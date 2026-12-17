@SCRUM-36
Feature: Operator opens maintenance tickets by hand and assigns them to a technician
  As an operator, I want to open tickets with an SLA deadline and assign them to a technician,
  so that every repair has a deadline and someone responsible for it.

  Scenario: A NORMAL ticket opened by hand is due in 24 hours
    Given scooter "SC-301" is available at hub "WH-A"
    When I open a "NORMAL" ticket for scooter "SC-301" because "Guiador solto"
    Then scooter "SC-301" is in MAINTENANCE with a ticket due 24 hours after it was opened

  Scenario: A CRITICAL ticket opened by hand is due in 4 hours
    Given scooter "SC-302" is available at hub "WH-A"
    When I open a "CRITICAL" ticket for scooter "SC-302" because "Travão partido"
    Then scooter "SC-302" is in MAINTENANCE with a ticket due 4 hours after it was opened

  Scenario: A scooter cannot have two open tickets
    Given scooter "SC-303" reported a "BRAKE_SENSOR" fault at 9:00
    When I open a "NORMAL" ticket for scooter "SC-303" because "Pneu furado"
    Then the ticket request is refused with status 409 and the reason "scooter already has an open ticket"

  Scenario: The technician sees the tickets assigned to him
    Given scooter "SC-304" reported a "BRAKE_SENSOR" fault at 9:00
    And "rui@altamar.example" is a technician
    When I assign its ticket to "rui@altamar.example"
    Then "rui@altamar.example" sees the ticket of "SC-304" among his tickets

  Scenario: Only technicians are given tickets
    Given scooter "SC-305" reported a "BRAKE_SENSOR" fault at 9:00
    And "carlos@altamar.example" is an employee
    When I assign its ticket to "carlos@altamar.example"
    Then the ticket request is refused with status 409 and the reason "not a technician"
