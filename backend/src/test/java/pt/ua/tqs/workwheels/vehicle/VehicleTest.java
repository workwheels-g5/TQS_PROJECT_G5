package pt.ua.tqs.workwheels.vehicle;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import pt.ua.tqs.workwheels.hub.Hub;

class VehicleTest {

    private static final Instant NINE = Instant.parse("2026-12-01T09:00:00Z");

    private final Vehicle scooter = Vehicle.registerAt("SC-001", new Hub("WH-A", "Armazém A", 8));

    @Test
    void availableScooterWithFullBatteryIsBookable() {
        assertThat(scooter.isBookable()).isTrue();
    }

    @Test
    void scooterWithExactlyTwentyPercentIsBookable() {
        scooter.recordTelemetry(NINE, 20, true, null, null, 0);

        assertThat(scooter.isBookable()).isTrue();
    }

    @Test
    void scooterBelowTwentyPercentIsNotBookable() {
        scooter.recordTelemetry(NINE, 19, true, null, null, 0);

        assertThat(scooter.isBookable()).isFalse();
    }

    @Test
    void telemetryUpdatesBatteryLockPositionAndSpeed() {
        boolean applied = scooter.recordTelemetry(NINE, 64, false, 40.63, -8.65, 12.5);

        assertThat(applied).isTrue();
        assertThat(scooter.getBatteryLevel()).isEqualTo(64);
        assertThat(scooter.isLocked()).isFalse();
        assertThat(scooter.getLatitude()).isEqualTo(40.63);
        assertThat(scooter.getLongitude()).isEqualTo(-8.65);
        assertThat(scooter.getSpeedKmh()).isEqualTo(12.5);
        assertThat(scooter.getLastTelemetryAt()).isEqualTo(NINE);
    }

    @Test
    void olderTelemetryDoesNotOverwriteNewerReading() {
        scooter.recordTelemetry(NINE, 50, true, null, null, 0);

        boolean applied = scooter.recordTelemetry(NINE.minusSeconds(30), 90, true, null, null, 0);

        assertThat(applied).isFalse();
        assertThat(scooter.getBatteryLevel()).isEqualTo(50);
    }

    @Test
    void batteryBelowTenPercentIsCritical() {
        scooter.recordTelemetry(NINE, 9, true, null, null, 0);

        assertThat(scooter.hasCriticalBattery()).isTrue();
    }

    @Test
    void batteryAtTenPercentIsNotCritical() {
        scooter.recordTelemetry(NINE, 10, true, null, null, 0);

        assertThat(scooter.hasCriticalBattery()).isFalse();
    }

    @Test
    void scooterInMaintenanceIsNotBookable() {
        scooter.sendToMaintenance();

        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.MAINTENANCE);
        assertThat(scooter.isBookable()).isFalse();
    }
}
