package pt.ua.tqs.workwheels.maintenance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.NotFoundException;
import pt.ua.tqs.workwheels.hub.Hub;
import pt.ua.tqs.workwheels.vehicle.Vehicle;
import pt.ua.tqs.workwheels.vehicle.VehicleRepository;
import pt.ua.tqs.workwheels.vehicle.VehicleStatus;

class TicketServiceTest {

    private static final Instant NINE = Instant.parse("2026-12-01T09:00:00Z");
    private static final Instant HALF_PAST_TEN = Instant.parse("2026-12-01T10:30:00Z");

    private final MaintenanceTicketRepository tickets = mock(MaintenanceTicketRepository.class);
    private final VehicleRepository vehicles = mock(VehicleRepository.class);
    private final ReservationPort reservations = mock(ReservationPort.class);
    private final TicketService service =
            new TicketService(tickets, vehicles, reservations, Clock.fixed(HALF_PAST_TEN, ZoneOffset.UTC));

    private Vehicle scooter;
    private MaintenanceTicket ticket;

    @BeforeEach
    void aScooterWithAnOpenTicket() {
        scooter = scooterWithId("SC-001", 7L);
        scooter.markForMaintenance();
        ticket = ticketWithId(scooter, 5L, NINE);
        when(tickets.findWithLockById(5L)).thenReturn(Optional.of(ticket));
        when(vehicles.findWithLockById(7L)).thenReturn(Optional.of(scooter));
    }

    @Test
    void listsTheOpenTicketsInTheRepositoryOrderWithTheOverdueFlag() {
        MaintenanceTicket late = ticketWithId(scooterWithId("SC-002", 8L), 6L, NINE.minusSeconds(5 * 3600));
        when(tickets.findByStatusOrderByDueAtAscIdAsc(MaintenanceStatus.OPEN)).thenReturn(List.of(late, ticket));

        List<TicketDto> open = service.openTickets();

        assertThat(open).extracting(TicketDto::vehicleCode).containsExactly("SC-002", "SC-001");
        assertThat(open).extracting(TicketDto::overdue).containsExactly(true, false);
        assertThat(open.get(1).hubCode()).isEqualTo("WH-A");
        assertThat(open.get(1).repairMinutes()).isNull();
    }

    @Test
    void closingRecordsTheInterventionAndTheRepairTime() {
        TicketDto closed = service.close(5L, "Brake sensor replaced");

        assertThat(closed.status()).isEqualTo(MaintenanceStatus.CLOSED);
        assertThat(closed.intervention()).isEqualTo("Brake sensor replaced");
        assertThat(closed.closedAt()).isEqualTo(HALF_PAST_TEN);
        assertThat(closed.repairMinutes()).isEqualTo(90L);
        assertThat(closed.overdue()).isFalse();
    }

    @Test
    void closingReturnsTheScooterToTheFleet() {
        service.close(5L, "Brake sensor replaced");

        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
    }

    @Test
    void closingEndsTheReservationMadeBeforeTheFault() {
        service.close(5L, "Brake sensor replaced");

        verify(reservations).endActiveReservationOf(7L);
    }

    @Test
    void closingTheTicketOfAScooterInUseIsRefused() {
        Vehicle riding = scooterWithId("SC-003", 9L);
        riding.startRide();
        riding.markForMaintenance();
        when(tickets.findWithLockById(6L)).thenReturn(Optional.of(ticketWithId(riding, 6L, NINE)));
        when(vehicles.findWithLockById(9L)).thenReturn(Optional.of(riding));

        assertThatThrownBy(() -> service.close(6L, "Brake sensor replaced"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("scooter still in use");
        assertThat(riding.getStatus()).isEqualTo(VehicleStatus.IN_USE);
        verifyNoInteractions(reservations);
    }

    @Test
    void closingStoresTheInterventionWithoutSurroundingSpaces() {
        assertThat(service.close(5L, "  Battery swapped \n").intervention()).isEqualTo("Battery swapped");
    }

    @Test
    void closingAnUnknownTicketIsRefused() {
        when(tickets.findWithLockById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.close(99L, "Battery swapped"))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("ticket 99 not found");
        verifyNoInteractions(vehicles);
    }

    @Test
    void closingAClosedTicketIsRefusedAndKeepsTheFirstIntervention() {
        service.close(5L, "Brake sensor replaced");

        assertThatThrownBy(() -> service.close(5L, "Battery swapped"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("ticket already closed");
        assertThat(ticket.getIntervention()).isEqualTo("Brake sensor replaced");
    }

    private static Vehicle scooterWithId(String code, long id) {
        Vehicle vehicle = Vehicle.registerAt(code, new Hub("WH-A", "Armazém A", 8));
        ReflectionTestUtils.setField(vehicle, "id", id);
        return vehicle;
    }

    private static MaintenanceTicket ticketWithId(Vehicle vehicle, long id, Instant openedAt) {
        MaintenanceTicket opened =
                MaintenanceTicket.open(vehicle, "BRAKE_SENSOR", MaintenancePriority.CRITICAL, openedAt);
        ReflectionTestUtils.setField(opened, "id", id);
        return opened;
    }
}
