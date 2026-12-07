package pt.ua.tqs.workwheels.telemetry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pt.ua.tqs.workwheels.hub.Hub;
import pt.ua.tqs.workwheels.maintenance.MaintenanceService;
import pt.ua.tqs.workwheels.vehicle.Vehicle;
import pt.ua.tqs.workwheels.vehicle.VehicleRepository;

@ExtendWith(MockitoExtension.class)
class TelemetryServiceTest {

    private static final Instant NINE = Instant.parse("2026-12-01T09:00:00Z");

    @Mock
    private VehicleRepository vehicles;

    @Mock
    private MaintenanceService maintenance;

    private final SimpleMeterRegistry meters = new SimpleMeterRegistry();

    /** The backend receives every reading 2 s after it was published. */
    private final Clock clock = Clock.fixed(NINE.plusSeconds(2), ZoneOffset.UTC);

    private TelemetryService service;

    private final Vehicle scooter = Vehicle.registerAt("SC-001", new Hub("WH-A", "Armazém A", 8));

    @BeforeEach
    void createService() {
        service = new TelemetryService(vehicles, maintenance, meters, clock);
    }

    @Test
    void readingUpdatesTheScooterState() {
        when(vehicles.findByCode("SC-001")).thenReturn(Optional.of(scooter));

        service.receive(reading(64, new TelemetryReading.Position(40.63, -8.65)));

        assertThat(scooter.getBatteryLevel()).isEqualTo(64);
        assertThat(scooter.getLatitude()).isEqualTo(40.63);
        assertThat(scooter.getLastTelemetryAt()).isEqualTo(NINE);
    }

    @Test
    void lowBatteryReadingMakesTheScooterNotBookable() {
        when(vehicles.findByCode("SC-001")).thenReturn(Optional.of(scooter));

        service.receive(reading(15, null));

        assertThat(scooter.isBookable()).isFalse();
    }

    @Test
    void readingWithoutPositionClearsThePosition() {
        when(vehicles.findByCode("SC-001")).thenReturn(Optional.of(scooter));

        service.receive(reading(80, null));

        assertThat(scooter.getLatitude()).isNull();
        assertThat(scooter.getLongitude()).isNull();
    }

    @Test
    void readingForUnknownScooterIsIgnored() {
        when(vehicles.findByCode("SC-001")).thenReturn(Optional.empty());

        assertThatNoException().isThrownBy(() -> service.receive(reading(50, null)));
    }

    @Test
    void outOfOrderReadingIsIgnored() {
        scooter.recordTelemetry(NINE.plusSeconds(60), 40, true, null, null, 0);
        when(vehicles.findByCode("SC-001")).thenReturn(Optional.of(scooter));

        service.receive(reading(90, null));

        assertThat(scooter.getBatteryLevel()).isEqualTo(40);
    }

    private static TelemetryReading reading(int battery, TelemetryReading.Position position) {
        return new TelemetryReading("SC-001", NINE, battery, "WH-A", position, true, 0);
    }

    @Test
    void criticalBatteryOpensAnAutomaticTicket() {
        when(vehicles.findByCode("SC-001")).thenReturn(Optional.of(scooter));

        service.receive(reading(9, null));

        verify(maintenance).openAutomaticTicket(scooter, TelemetryService.CRITICAL_BATTERY_REASON, NINE);
    }

    @Test
    void batteryAtTheThresholdDoesNotOpenATicket() {
        when(vehicles.findByCode("SC-001")).thenReturn(Optional.of(scooter));

        service.receive(reading(10, null));

        verify(maintenance, never()).openAutomaticTicket(any(), anyString(), any());
    }

    @Test
    void outOfOrderCriticalReadingDoesNotOpenATicket() {
        scooter.recordTelemetry(NINE.plusSeconds(60), 40, true, null, null, 0);
        when(vehicles.findByCode("SC-001")).thenReturn(Optional.of(scooter));

        service.receive(reading(5, null));

        verify(maintenance, never()).openAutomaticTicket(any(), anyString(), any());
    }

    @Test
    void faultEventOpensAnAutomaticTicket() {
        when(vehicles.findByCode("SC-001")).thenReturn(Optional.of(scooter));

        service.receiveFault(new FaultEvent("SC-001", NINE, FaultEvent.FAULT, "BRAKE_SENSOR"));

        verify(maintenance).openAutomaticTicket(scooter, "FAULT BRAKE_SENSOR", NINE);
    }

    @Test
    void eventThatIsNotAFaultIsIgnored() {
        service.receiveFault(new FaultEvent("SC-001", NINE, "DOCKED", null));

        verify(maintenance, never()).openAutomaticTicket(any(), anyString(), any());
    }

    @Test
    void faultForUnknownScooterIsIgnored() {
        when(vehicles.findByCode("SC-001")).thenReturn(Optional.empty());

        service.receiveFault(new FaultEvent("SC-001", NINE, FaultEvent.FAULT, "BRAKE_SENSOR"));

        verify(maintenance, never()).openAutomaticTicket(any(), anyString(), any());
    }

    @Test
    void appliedReadingRecordsTheTelemetryLag() {
        when(vehicles.findByCode("SC-001")).thenReturn(Optional.of(scooter));

        service.receive(reading(80, null));

        Timer lag = meters.get(TelemetryService.LAG_METRIC).timer();
        assertThat(lag.count()).isEqualTo(1);
        assertThat(lag.totalTime(TimeUnit.SECONDS)).isEqualTo(2.0);
    }

    @Test
    void readingFromTheFutureDoesNotRecordANegativeLag() {
        when(vehicles.findByCode("SC-001")).thenReturn(Optional.of(scooter));

        service.receive(new TelemetryReading("SC-001", NINE.plusSeconds(10), 80, "WH-A", null, true, 0));

        assertThat(meters.get(TelemetryService.LAG_METRIC).timer().totalTime(TimeUnit.SECONDS)).isZero();
    }
}
