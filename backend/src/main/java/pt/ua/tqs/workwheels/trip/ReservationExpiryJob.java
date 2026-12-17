package pt.ua.tqs.workwheels.trip;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** R6: gives back the scooters whose reservation ran out. Each one has its own transaction. */
@Component
public class ReservationExpiryJob {

    private static final Logger log = LoggerFactory.getLogger(ReservationExpiryJob.class);

    private final ReservationService service;

    public ReservationExpiryJob(ReservationService service) {
        this.service = service;
    }

    @Scheduled(fixedDelayString = "${workwheels.reservations.expiry-check}",
            initialDelayString = "${workwheels.reservations.expiry-check}")
    public void expireOverdueReservations() {
        for (Long vehicleId : service.scootersWithOverdueReservation()) {
            try {
                service.expireReservationOf(vehicleId);
            } catch (RuntimeException e) {
                // One failure must not keep the other scooters held; the next run tries this one again.
                log.warn("Could not expire the reservation of scooter {}", vehicleId, e);
            }
        }
    }
}
