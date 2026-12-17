package pt.ua.tqs.workwheels.trip;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;

/** R2: the service only runs from 07:00 to 20:00, campus (Lisbon) time. */
final class OperatingHours {

    static final ZoneId CAMPUS_ZONE = ZoneId.of("Europe/Lisbon");
    static final LocalTime OPENS = LocalTime.of(7, 0);
    static final LocalTime CLOSES = LocalTime.of(20, 0);

    /** Last moment to reserve: leaves time to pick the scooter up and ride (R1, R6) before closing. */
    static final LocalTime LAST_RESERVATION = LocalTime.of(19, 15);

    static final String TOO_LATE_TO_RESERVE_REASON = "reservations only until 19:15";
    static final String CLOSED_REASON = "outside operating hours (07:00-20:00)";

    private OperatingHours() {
    }

    /** Up to 19:15 (inclusive); whether the service is open is a separate question. */
    static boolean isTooLateToReserveAt(Instant instant) {
        return instant.atZone(CAMPUS_ZONE).toLocalTime().isAfter(LAST_RESERVATION);
    }

    /** Open from 07:00 (inclusive) until 20:00 (exclusive). */
    static boolean isOpenAt(Instant instant) {
        LocalTime local = instant.atZone(CAMPUS_ZONE).toLocalTime();
        return !local.isBefore(OPENS) && local.isBefore(CLOSES);
    }
}
