package pt.ua.tqs.workwheels.trip;

import org.springframework.stereotype.Component;
import pt.ua.tqs.workwheels.maintenance.ReservationPort;

/**
 * The reservations side of closing a maintenance ticket (SCRUM-37). The reservation is CANCELLED, not EXPIRED: the
 * employee did not let it run out, the scooter broke.
 */
@Component
class ReservationPortAdapter implements ReservationPort {

    private final ReservationRepository reservations;

    ReservationPortAdapter(ReservationRepository reservations) {
        this.reservations = reservations;
    }

    @Override
    public void endActiveReservationOf(Long vehicleId) {
        reservations.findByVehicleIdAndStatus(vehicleId, ReservationStatus.ACTIVE).ifPresent(Reservation::cancel);
    }
}
