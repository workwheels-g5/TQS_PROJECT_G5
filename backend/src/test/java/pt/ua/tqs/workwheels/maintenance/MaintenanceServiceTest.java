package pt.ua.tqs.workwheels.maintenance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pt.ua.tqs.workwheels.hub.Hub;
import pt.ua.tqs.workwheels.vehicle.Vehicle;
import pt.ua.tqs.workwheels.vehicle.VehicleStatus;

@ExtendWith(MockitoExtension.class)
class MaintenanceServiceTest {

    private static final Instant NINE = Instant.parse("2026-12-07T09:00:00Z");

    @Mock
    private MaintenanceTicketRepository tickets;

    @InjectMocks
    private MaintenanceService service;

    private final Vehicle scooter = Vehicle.registerAt("SC-014", new Hub("WH-A", "Armazém A", 8));

    @Test
    void automaticTicketIsCriticalAndSendsTheScooterToMaintenance() {
        when(tickets.existsByVehicleAndStatus(scooter, TicketStatus.OPEN)).thenReturn(false);

        service.openAutomaticTicket(scooter, "FAULT BRAKE_SENSOR", NINE);

        ArgumentCaptor<MaintenanceTicket> saved = ArgumentCaptor.forClass(MaintenanceTicket.class);
        verify(tickets).save(saved.capture());
        assertThat(saved.getValue().getPriority()).isEqualTo(TicketPriority.CRITICAL);
        assertThat(saved.getValue().getDueAt()).isEqualTo(Instant.parse("2026-12-07T13:00:00Z"));
        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.MAINTENANCE);
    }

    @Test
    void noSecondTicketWhileOneIsOpen() {
        when(tickets.existsByVehicleAndStatus(scooter, TicketStatus.OPEN)).thenReturn(true);

        service.openAutomaticTicket(scooter, "CRITICAL_BATTERY", NINE);

        verify(tickets, never()).save(any());
    }

    @Test
    void scooterGoesToMaintenanceEvenWhenATicketIsAlreadyOpen() {
        when(tickets.existsByVehicleAndStatus(scooter, TicketStatus.OPEN)).thenReturn(true);

        service.openAutomaticTicket(scooter, "CRITICAL_BATTERY", NINE);

        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.MAINTENANCE);
    }
}
