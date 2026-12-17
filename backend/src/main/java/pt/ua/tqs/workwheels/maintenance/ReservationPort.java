package pt.ua.tqs.workwheels.maintenance;

/**
 * What the maintenance code needs from reservations, answered by the trip package so that maintenance does not
 * depend on it. The caller holds the scooter lock, as every reservation change does.
 */
public interface ReservationPort {

    /**
     * A scooter reserved before its fault went to maintenance, so the reservation no longer gives it to the
     * employee: when its ticket is closed, an ACTIVE reservation of the scooter is cancelled (R6, R8).
     */
    void endActiveReservationOf(Long vehicleId);
}
