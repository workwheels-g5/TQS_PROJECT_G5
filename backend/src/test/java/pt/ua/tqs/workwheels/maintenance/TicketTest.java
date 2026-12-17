package pt.ua.tqs.workwheels.maintenance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.vehicle.Vehicle;

/** MaintenanceTicket rules of the operator stories: overdue (SCRUM-36) and closing (SCRUM-37). */
class TicketTest {

    private static final Instant OPENED_AT = Instant.parse("2026-12-01T09:00:00Z");
    private static final Instant DUE_AT = OPENED_AT.plusSeconds(4 * 3600);

    private final MaintenanceTicket ticket = MaintenanceTicket.open(
            Vehicle.registerAt("SC-001", null), "BRAKE_SENSOR", MaintenancePriority.CRITICAL, OPENED_AT);

    @Test
    void anOpenTicketIsNotOverdueAtItsDeadline() {
        assertThat(ticket.isOverdueAt(DUE_AT)).isFalse();
    }

    @Test
    void anOpenTicketIsOverdueOneSecondAfterItsDeadline() {
        assertThat(ticket.isOverdueAt(DUE_AT.plusSeconds(1))).isTrue();
    }

    @Test
    void aTicketDoneLateIsNoLongerFlaggedOverdue() {
        ticket.close("Brake sensor replaced", DUE_AT.plusSeconds(60));

        assertThat(ticket.isOverdueAt(DUE_AT.plusSeconds(3600))).isFalse();
    }

    @Test
    void closingRecordsTheInterventionAndWhenItWasClosed() {
        Instant closedAt = OPENED_AT.plusSeconds(90 * 60);

        ticket.close("Brake sensor replaced", closedAt);

        assertThat(ticket.getStatus()).isEqualTo(MaintenanceStatus.CLOSED);
        assertThat(ticket.getIntervention()).isEqualTo("Brake sensor replaced");
        assertThat(ticket.getClosedAt()).isEqualTo(closedAt);
    }

    @Test
    void aTicketCannotBeClosedTwice() {
        ticket.close("Brake sensor replaced", OPENED_AT.plusSeconds(60));

        assertThatThrownBy(() -> ticket.close("Battery swapped", OPENED_AT.plusSeconds(120)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("ticket already closed");
        assertThat(ticket.getIntervention()).isEqualTo("Brake sensor replaced");
    }

    @Test
    void assigningRecordsTheTechnicianAndWhen() {
        Instant at = OPENED_AT.plusSeconds(600);

        ticket.assignTo("rui@altamar.example", at);

        assertThat(ticket.getAssignedTo()).isEqualTo("rui@altamar.example");
        assertThat(ticket.getAssignedAt()).isEqualTo(at);
    }

    @Test
    void anOpenTicketCanBeAssignedToAnotherTechnician() {
        ticket.assignTo("rui@altamar.example", OPENED_AT.plusSeconds(60));

        ticket.assignTo("ines@altamar.example", OPENED_AT.plusSeconds(120));

        assertThat(ticket.getAssignedTo()).isEqualTo("ines@altamar.example");
        assertThat(ticket.getAssignedAt()).isEqualTo(OPENED_AT.plusSeconds(120));
    }

    @Test
    void aTicketCannotBeAssignedOnceDone() {
        ticket.close("Brake sensor replaced", OPENED_AT.plusSeconds(60));

        assertThatThrownBy(() -> ticket.assignTo("rui@altamar.example", OPENED_AT.plusSeconds(120)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("ticket already closed");
        assertThat(ticket.getAssignedTo()).isNull();
    }
}
