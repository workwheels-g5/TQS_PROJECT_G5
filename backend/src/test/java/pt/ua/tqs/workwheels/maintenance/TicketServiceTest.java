package pt.ua.tqs.workwheels.maintenance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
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
import pt.ua.tqs.workwheels.auth.EmployeeDirectory;
import pt.ua.tqs.workwheels.auth.EmployeeDirectory.Technician;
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
    private final EmployeeDirectory employees = mock(EmployeeDirectory.class);
    private final TicketService service = new TicketService(tickets, vehicles, reservations, employees,
            Clock.fixed(HALF_PAST_TEN, ZoneOffset.UTC));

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

    @Test
    void opensANormalTicketByHandDueIn24Hours() {
        Vehicle available = availableForUpdate("SC-010", 10L);

        TicketDto opened = service.open("SC-010", "  Guiador solto ", MaintenancePriority.NORMAL);

        assertThat(opened.dueAt()).isEqualTo(HALF_PAST_TEN.plusSeconds(24 * 3600));
        assertThat(opened.openedAt()).isEqualTo(HALF_PAST_TEN);
        assertThat(opened.reason()).isEqualTo("Guiador solto");
        assertThat(available.getStatus()).isEqualTo(VehicleStatus.MAINTENANCE);
    }

    @Test
    void opensACriticalTicketByHandDueIn4Hours() {
        availableForUpdate("SC-010", 10L);

        TicketDto opened = service.open("SC-010", "Travão partido", MaintenancePriority.CRITICAL);

        assertThat(opened.dueAt()).isEqualTo(HALF_PAST_TEN.plusSeconds(4 * 3600));
        assertThat(opened.priority()).isEqualTo(MaintenancePriority.CRITICAL);
    }

    @Test
    void openingByHandWaitsForTheEndOfATrip() {
        Vehicle riding = availableForUpdate("SC-010", 10L);
        riding.startRide();

        service.open("SC-010", "Travão partido", MaintenancePriority.CRITICAL);

        assertThat(riding.getStatus()).isEqualTo(VehicleStatus.IN_USE);
        verify(tickets).save(any(MaintenanceTicket.class));
    }

    @Test
    void openingByHandIsRefusedWhenTheScooterAlreadyHasAnOpenTicket() {
        availableForUpdate("SC-010", 10L);
        when(tickets.existsByVehicleIdAndStatus(10L, MaintenanceStatus.OPEN)).thenReturn(true);

        assertThatThrownBy(() -> service.open("SC-010", "Pneu furado", MaintenancePriority.NORMAL))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("scooter already has an open ticket");
        verify(tickets, never()).save(any(MaintenanceTicket.class));
    }

    @Test
    void openingByHandIsRefusedForARetiredScooter() {
        Vehicle retired = availableForUpdate("SC-010", 10L);
        ReflectionTestUtils.setField(retired, "status", VehicleStatus.RETIRED);

        assertThatThrownBy(() -> service.open("SC-010", "Pneu furado", MaintenancePriority.NORMAL))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("scooter retired");
        verify(tickets, never()).save(any(MaintenanceTicket.class));
    }

    @Test
    void openingByHandForAnUnknownScooterIsRefused() {
        when(vehicles.findByCodeForUpdate("SC-999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.open("SC-999", "Pneu furado", MaintenancePriority.NORMAL))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("scooter SC-999 not found");
    }

    @Test
    void assigningGivesTheTicketToTheTechnician() {
        when(employees.technician("Rui@altamar.example"))
                .thenReturn(Optional.of(new Technician("Rui Costa", "rui@altamar.example")));

        TicketDto assigned = service.assign(5L, "Rui@altamar.example");

        assertThat(assigned.assignedTo()).isEqualTo("rui@altamar.example");
        assertThat(assigned.assignedAt()).isEqualTo(HALF_PAST_TEN);
    }

    @Test
    void assigningToSomeoneWhoIsNotATechnicianIsRefused() {
        when(employees.technician("carlos@altamar.example")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.assign(5L, "carlos@altamar.example"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("not a technician");
        assertThat(ticket.getAssignedTo()).isNull();
    }

    @Test
    void assigningAnUnknownTicketIsRefused() {
        when(tickets.findWithLockById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.assign(99L, "rui@altamar.example"))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("ticket 99 not found");
    }

    @Test
    void listsOnlyTheTicketsAssignedToTheTechnicianWhenAsked() {
        ticket.assignTo("rui@altamar.example", NINE);
        when(tickets.findByStatusAndAssignedToOrderByDueAtAscIdAsc(MaintenanceStatus.OPEN, "rui@altamar.example"))
                .thenReturn(List.of(ticket));

        assertThat(service.openTicketsOf("rui@altamar.example"))
                .extracting(TicketDto::vehicleCode, TicketDto::assignedTo)
                .containsExactly(tuple("SC-001", "rui@altamar.example"));
    }

    @Test
    void listsTheTechnicians() {
        List<Technician> technicians = List.of(new Technician("Rui Costa", "rui@altamar.example"));
        when(employees.technicians()).thenReturn(technicians);

        assertThat(service.technicians()).isEqualTo(technicians);
    }

    /** An AVAILABLE scooter with no open ticket, as the locking query returns it; saving a ticket returns it. */
    private Vehicle availableForUpdate(String code, long id) {
        Vehicle vehicle = scooterWithId(code, id);
        when(vehicles.findByCodeForUpdate(code)).thenReturn(Optional.of(vehicle));
        when(tickets.save(any(MaintenanceTicket.class))).thenAnswer(call -> call.getArgument(0));
        return vehicle;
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
