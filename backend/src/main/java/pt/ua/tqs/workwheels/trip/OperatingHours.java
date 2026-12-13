package pt.ua.tqs.workwheels.trip;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;

/** R2: the service only runs from 07:00 to 20:00, campus (Lisbon) time. */
final class OperatingHours {

    static final ZoneId CAMPUS_ZONE = ZoneId.of("Europe/Lisbon");
    static final LocalTime OPENS = LocalTime.of(7, 0);
    static final LocalTime CLOSES = LocalTime.of(20, 0);

    static final String CLOSED_REASON = "outside operating hours (07:00-20:00)";

    private OperatingHours() {
    }

    /** Open from 07:00 (inclusive) until 20:00 (exclusive). */
    static boolean isOpenAt(Instant instant) {
        LocalTime local = instant.atZone(CAMPUS_ZONE).toLocalTime();
        return !local.isBefore(OPENS) && local.isBefore(CLOSES);
    }
}
