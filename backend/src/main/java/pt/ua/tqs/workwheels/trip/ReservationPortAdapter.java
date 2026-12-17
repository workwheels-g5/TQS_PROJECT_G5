package pt.ua.tqs.workwheels.trip;

import org.springframework.stereotype.Component;
import pt.ua.tqs.workwheels.maintenance.ReservationPort;

/** The reservations side of closing a maintenance ticket (SCRUM-37). */
@Component
class ReservationPortAdapter implements ReservationPort {

    private final ReservationRepository reservations;

    ReservationPortAdapter(ReservationRepository reservations) {
        this.reservations = reservations;
    }

    @Override
    public void endActiveReservationOf(Long vehicleId) {
        reservations.findByVehicleIdAndStatus(vehicleId, ReservationStatus.ACTIVE).ifPresent(Reservation::expire);
    }
}
