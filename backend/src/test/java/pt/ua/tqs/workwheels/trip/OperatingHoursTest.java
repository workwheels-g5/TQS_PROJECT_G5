package pt.ua.tqs.workwheels.trip;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OperatingHoursTest {

    @ParameterizedTest(name = "{0} -> open: {1}")
    @CsvSource({
        // December: Lisbon is on UTC
        "2026-12-01T06:59:00Z, false",
        "2026-12-01T07:00:00Z, true",
        "2026-12-01T19:59:00Z, true",
        "2026-12-01T20:00:00Z, false",
        "2026-12-01T20:30:00Z, false",
        // July: Lisbon is on UTC+1, so 06:30 UTC is 07:30 there
        "2026-07-01T06:30:00Z, true",
        "2026-07-01T19:30:00Z, false"
    })
    void serviceRunsFromSevenToEightInLisbonTime(Instant at, boolean open) {
        assertThat(OperatingHours.isOpenAt(at)).isEqualTo(open);
    }

    @ParameterizedTest(name = "{0} -> too late to reserve: {1}")
    @CsvSource({
        "2026-12-01T19:14:59Z, false",
        "2026-12-01T19:15:00Z, false",
        "2026-12-01T19:15:01Z, true",
        // July: 18:15 UTC is 19:15 in Lisbon
        "2026-07-01T18:15:00Z, false",
        "2026-07-01T18:15:01Z, true"
    })
    void reservationsStopAfterQuarterPastSevenInLisbonTime(Instant at, boolean tooLate) {
        assertThat(OperatingHours.isTooLateToReserveAt(at)).isEqualTo(tooLate);
    }
}
