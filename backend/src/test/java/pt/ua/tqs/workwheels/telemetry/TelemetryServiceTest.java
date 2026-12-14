package pt.ua.tqs.workwheels.telemetry;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import pt.ua.tqs.workwheels.hub.Hub;
import pt.ua.tqs.workwheels.maintenance.MaintenanceService;
import pt.ua.tqs.workwheels.vehicle.Vehicle;
import pt.ua.tqs.workwheels.vehicle.VehicleRepository;

@ExtendWith(MockitoExtension.class)
class TelemetryServiceTest {

    private static final Instant NINE =
            Instant.parse("2026-12-01T09:00:00Z");

    @Mock
    private VehicleRepository vehicles;

    @Mock
    private MaintenanceService maintenance;

    @InjectMocks
    private TelemetryService service;

    private final Vehicle scooter = Vehicle.registerAt(
            "SC-001", new Hub("WH-A", "Armazém A", 8));

    @Test
    void readingUpdatesTheScooterState() {
        when(vehicles.findByCodeForUpdate("SC-001"))
                .thenReturn(Optional.of(scooter));

        service.receive(reading(
                64, new TelemetryReading.Position(40.63, -8.65)));

        assertThat(scooter.getBatteryLevel()).isEqualTo(64);
        assertThat(scooter.getLatitude()).isEqualTo(40.63);
        assertThat(scooter.getLastTelemetryAt()).isEqualTo(NINE);
    }

    @Test
    void lowBatteryReadingMakesTheScooterNotBookable() {
        when(vehicles.findByCodeForUpdate("SC-001"))
                .thenReturn(Optional.of(scooter));

        service.receive(reading(15, null));

        assertThat(scooter.isBookable()).isFalse();
    }

    @Test
    void readingWithoutPositionClearsThePosition() {
        when(vehicles.findByCodeForUpdate("SC-001"))
                .thenReturn(Optional.of(scooter));

        service.receive(reading(80, null));

        assertThat(scooter.getLatitude()).isNull();
        assertThat(scooter.getLongitude()).isNull();
    }

    @Test
    void readingForUnknownScooterIsIgnored() {
        when(vehicles.findByCodeForUpdate("SC-001"))
                .thenReturn(Optional.empty());

        assertThatNoException()
                .isThrownBy(() -> service.receive(reading(50, null)));
    }

    @Test
    void outOfOrderReadingIsIgnored() {
        scooter.recordTelemetry(
                NINE.plusSeconds(60), 40, true, null, null, 0);

        when(vehicles.findByCodeForUpdate("SC-001"))
                .thenReturn(Optional.of(scooter));

        service.receive(reading(90, null));

        assertThat(scooter.getBatteryLevel()).isEqualTo(40);
    }

    @Test
    void criticalBatteryOpensMaintenanceTicket() {
        when(vehicles.findByCodeForUpdate("SC-001"))
                .thenReturn(Optional.of(scooter));

        service.receive(reading(9, null));

        verify(maintenance).openCriticalTicket(
                scooter, "LOW_BATTERY", NINE);
    }

    @Test
    void batteryAtTenDoesNotOpenMaintenanceTicket() {
        when(vehicles.findByCodeForUpdate("SC-001"))
                .thenReturn(Optional.of(scooter));

        service.receive(reading(10, null));

        verifyNoInteractions(maintenance);
    }

    @Test
    void outOfOrderCriticalBatteryDoesNotOpenTicket() {
        scooter.recordTelemetry(
                NINE.plusSeconds(60), 40, true, null, null, 0);

        when(vehicles.findByCodeForUpdate("SC-001"))
                .thenReturn(Optional.of(scooter));

        service.receive(reading(9, null));

        verifyNoInteractions(maintenance);
    }

    @Test
    void unknownScooterDoesNotOpenMaintenanceTicket() {
        when(vehicles.findByCodeForUpdate("SC-001"))
                .thenReturn(Optional.empty());

        service.receive(reading(9, null));

        verifyNoInteractions(maintenance);
    }


    @Test
    void faultEventOpensMaintenanceTicket() {
        when(vehicles.findByCodeForUpdate("SC-001"))
                .thenReturn(Optional.of(scooter));

        service.receiveFault(new FaultEvent(
                "SC-001", NINE, "FAULT", "BRAKE_SENSOR"));

        verify(maintenance).openCriticalTicket(
                scooter, "BRAKE_SENSOR", NINE);
    }

    @Test
    void faultEventForUnknownScooterIsIgnored() {
        when(vehicles.findByCodeForUpdate("SC-999"))
                .thenReturn(Optional.empty());

        service.receiveFault(new FaultEvent(
                "SC-999", NINE, "FAULT", "BRAKE_SENSOR"));

        verifyNoInteractions(maintenance);
    }


    private static TelemetryReading reading(
            int battery, TelemetryReading.Position position) {

        return new TelemetryReading(
                "SC-001", NINE, battery, "WH-A", position, true, 0);
    }
}
