package pt.ua.tqs.workwheels.maintenance;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.springframework.test.util.ReflectionTestUtils;

import pt.ua.tqs.workwheels.vehicle.Vehicle;
import pt.ua.tqs.workwheels.vehicle.VehicleStatus;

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

          @Test
    void retiredVehicleRemainsRetired() {
        ReflectionTestUtils.setField(
                vehicle, "status", VehicleStatus.RETIRED);

        service.openCriticalTicket(
                vehicle, "LOW_BATTERY", EVENT_TIME);

        assertThat(vehicle.getStatus())
                .isEqualTo(VehicleStatus.RETIRED);
    }

    @Test
    void doesNotOpenTicketForRetiredVehicle() {
        ReflectionTestUtils.setField(
                vehicle, "status", VehicleStatus.RETIRED);

        service.openCriticalTicket(
                vehicle, "BRAKE_SENSOR", EVENT_TIME);

        verifyNoInteractions(tickets);
    }

    @Test
    void vehicleInUseRemainsInUse() {
        ReflectionTestUtils.setField(
                vehicle, "status", VehicleStatus.IN_USE);

        service.openCriticalTicket(
                vehicle, "BRAKE_SENSOR", EVENT_TIME);

        assertThat(vehicle.getStatus())
                .isEqualTo(VehicleStatus.IN_USE);
    }

    @Test
    void opensTicketForVehicleInUse() {
        ReflectionTestUtils.setField(
                vehicle, "status", VehicleStatus.IN_USE);

        service.openCriticalTicket(
                vehicle, "BRAKE_SENSOR", EVENT_TIME);

        verify(tickets).save(any(MaintenanceTicket.class));
    }

    @Test
    void returnsTrueWhenVehicleHasOpenTicket() {
        when(tickets.existsByVehicleIdAndStatus(
                vehicle.getId(), MaintenanceStatus.OPEN))
                .thenReturn(true);

        assertThat(service.hasOpenTicket(vehicle.getId()))
                .isTrue();
    }

    @Test
    void returnsFalseWhenVehicleHasNoOpenTicket() {
        when(tickets.existsByVehicleIdAndStatus(
                vehicle.getId(), MaintenanceStatus.OPEN))
                .thenReturn(false);

        assertThat(service.hasOpenTicket(vehicle.getId()))
                .isFalse();
    }
}
