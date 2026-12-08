package pt.ua.tqs.workwheels.maintenance;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import pt.ua.tqs.workwheels.vehicle.Vehicle;
import pt.ua.tqs.workwheels.vehicle.VehicleStatus;

import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.assertThat;

class MaintenanceServiceTest {

    private MaintenanceTicketRepository tickets;
    private MaintenanceService service;
    private Vehicle vehicle;

    private static final Instant EVENT_TIME =
            Instant.parse("2026-12-08T10:00:00Z");

    @BeforeEach
    void setUp() {
        tickets = mock(MaintenanceTicketRepository.class);
        service = new MaintenanceService(tickets);
        vehicle = Vehicle.registerAt("SC-001", null);
    }

    @Test
    void opensTicketWhenNoOpenTicketExists() {
        when(tickets.existsByVehicleIdAndStatus(
                vehicle.getId(), MaintenanceStatus.OPEN))
                .thenReturn(false);

        service.openCriticalTicket(
                vehicle, "LOW_BATTERY", EVENT_TIME);

        verify(tickets).save(any(MaintenanceTicket.class));
    }

    @Test
    void doesNotOpenDuplicateTicket() {
        when(tickets.existsByVehicleIdAndStatus(
                vehicle.getId(), MaintenanceStatus.OPEN))
                .thenReturn(true);

        service.openCriticalTicket(
                vehicle, "LOW_BATTERY", EVENT_TIME);

        verify(tickets, never())
                .save(any(MaintenanceTicket.class));
    }

    @Test
    void movesVehicleToMaintenance() {
        service.openCriticalTicket(
                vehicle, "LOW_BATTERY", EVENT_TIME);

        assertThat(vehicle.getStatus())
                .isEqualTo(VehicleStatus.MAINTENANCE);
    }
}