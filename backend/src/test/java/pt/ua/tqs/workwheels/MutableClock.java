package pt.ua.tqs.workwheels;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** A clock the tests can set, so rules that depend on the time (R2) do not depend on when the build runs. */
public class MutableClock extends Clock {

    /** A Tuesday at 10:00 in Lisbon (UTC in December): inside the operating hours. */
    public static final Instant DEFAULT_NOW = Instant.parse("2026-12-01T10:00:00Z");

    private Instant now = DEFAULT_NOW;

    public void setInstant(Instant instant) {
        this.now = instant;
    }

    public void reset() {
        this.now = DEFAULT_NOW;
    }

    @Override
    public Instant instant() {
        return now;
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return Clock.fixed(now, zone);
    }
}
