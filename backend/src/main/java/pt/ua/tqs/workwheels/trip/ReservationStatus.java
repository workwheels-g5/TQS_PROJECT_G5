package pt.ua.tqs.workwheels.trip;

public enum ReservationStatus {
    ACTIVE,
    /** The employee started the trip in time. */
    FULFILLED,
    /** R6: the trip did not start in time. */
    EXPIRED,
    /** The employee gave the scooter back before starting the trip. */
    CANCELLED
}
