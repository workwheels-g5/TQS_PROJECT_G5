package pt.ua.tqs.workwheels.maintenance;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import pt.ua.tqs.workwheels.vehicle.Vehicle;

import static org.assertj.core.api.Assertions.assertThat;

class MaintenanceTicketTest {

    private static final Instant OPENED_AT =
            Instant.parse("2026-12-08T10:00:00Z");

    private final Vehicle vehicle =
            Vehicle.registerAt("SC-001", null);

    @Test
    void criticalTicketHasFourHourDeadline() {
        MaintenanceTicket ticket = MaintenanceTicket.open(
                vehicle,
                "LOW_BATTERY",
                MaintenancePriority.CRITICAL,
                OPENED_AT
        );

        assertThat(ticket.getDueAt())
                .isEqualTo(OPENED_AT.plusSeconds(4 * 3600));
    }

    @Test
    void normalTicketHasTwentyFourHourDeadline() {
        MaintenanceTicket ticket = MaintenanceTicket.open(
                vehicle,
                "REPORTED_PROBLEM",
                MaintenancePriority.NORMAL,
                OPENED_AT
        );

        assertThat(ticket.getDueAt())
                .isEqualTo(OPENED_AT.plusSeconds(24 * 3600));
    }

    @Test
    void newTicketHasOpenStatus() {
        MaintenanceTicket ticket = MaintenanceTicket.open(
                vehicle,
                "BRAKE_SENSOR",
                MaintenancePriority.CRITICAL,
                OPENED_AT
        );

        assertThat(ticket.getStatus())
                .isEqualTo(MaintenanceStatus.OPEN);
    }
}
