package pt.ua.tqs.workwheels.maintenance;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import pt.ua.tqs.workwheels.hub.Hub;
import pt.ua.tqs.workwheels.vehicle.Vehicle;

class MaintenanceTicketTest {

    private static final Instant NINE = Instant.parse("2026-12-07T09:00:00Z");

    private final Vehicle scooter = Vehicle.registerAt("SC-014", new Hub("WH-A", "Armazém A", 8));

    @Test
    void criticalTicketIsDueFourHoursAfterOpening() {
        MaintenanceTicket ticket = MaintenanceTicket.open(scooter, TicketPriority.CRITICAL, "FAULT BRAKE_SENSOR", NINE);

        assertThat(ticket.getDueAt()).isEqualTo(Instant.parse("2026-12-07T13:00:00Z"));
    }

    @Test
    void normalTicketIsDueOneDayAfterOpening() {
        MaintenanceTicket ticket = MaintenanceTicket.open(scooter, TicketPriority.NORMAL, "Loose handlebar", NINE);

        assertThat(ticket.getDueAt()).isEqualTo(Instant.parse("2026-12-08T09:00:00Z"));
    }

    @Test
    void newTicketIsOpenForTheScooter() {
        MaintenanceTicket ticket = MaintenanceTicket.open(scooter, TicketPriority.CRITICAL, "FAULT BRAKE_SENSOR", NINE);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(ticket.getVehicle()).isSameAs(scooter);
        assertThat(ticket.getOpenedAt()).isEqualTo(NINE);
        assertThat(ticket.getReason()).isEqualTo("FAULT BRAKE_SENSOR");
        assertThat(ticket.getPriority()).isEqualTo(TicketPriority.CRITICAL);
    }
}
