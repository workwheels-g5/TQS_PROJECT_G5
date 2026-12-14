@SCRUM-30
Feature: Reserve a scooter
  As an employee, I want to reserve a scooter so it is there when I reach the hub.

  Scenario: Successful reservation
    Given an available scooter with battery >= 20%
    And I have no active reservation or trip
    When I reserve it
    Then it is RESERVED for 10 minutes

  Scenario: Reservation expires
    Given a reservation made more than 10 minutes ago with no trip started
    Then the scooter returns to AVAILABLE

  Scenario: Department quota reached
    Given my department already has its maximum scooters in use
    When I try to reserve
    Then it is rejected with reason "department quota"
