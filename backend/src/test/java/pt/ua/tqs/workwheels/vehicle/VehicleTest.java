package pt.ua.tqs.workwheels.vehicle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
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
    void startingARideLeavesTheHubAndPutsTheScooterInUse() {
        scooter.startRide();

        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.IN_USE);
        assertThat(scooter.getHub()).isNull();
    }

    @Test
    void aRideCanStartWithExactlyTwentyPercent() {
        scooter.recordTelemetry(NINE, 20, true, null, null, 0);

        scooter.startRide();

        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.IN_USE);
    }

    @Test
    void aRideCannotStartBelowTwentyPercent() {
        scooter.recordTelemetry(NINE, 19, true, null, null, 0);

        assertThatThrownBy(scooter::startRide)
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("battery below 20 %");
        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
    }

    @Test
    void aScooterAlreadyInUseCannotStartAnotherRide() {
        scooter.startRide();

        assertThatThrownBy(scooter::startRide)
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("scooter not available");
    }

    @Test
    void endingARideDocksTheScooterAvailableAtTheDestination() {
        Hub production = new Hub("PROD", "Produção", 15);
        scooter.startRide();

        scooter.endRideAt(production);

        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
        assertThat(scooter.getHub()).isSameAs(production);
    }

    @Test
    void aScooterThatIsNotInUseCannotEndARide() {
        Hub production = new Hub("PROD", "Produção", 15);

        assertThatThrownBy(() -> scooter.endRideAt(production)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void aScooterInMaintenanceReturnsToTheFleetAvailableAtItsHub() {
        Hub warehouse = scooter.getHub();
        scooter.markForMaintenance();

        scooter.returnToFleet();

        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
        assertThat(scooter.getHub()).isSameAs(warehouse);
    }

    @Test
    void aScooterReservedBeforeItsFaultIsAvailableAfterMaintenance() {
        scooter.reserve();
        scooter.markForMaintenance();

        scooter.returnToFleet();

        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
    }

    @Test
    void aScooterInUseCannotLeaveMaintenanceBeforeTheTripEnds() {
        scooter.startRide();
        scooter.markForMaintenance();

        assertThatThrownBy(() -> scooter.returnToFleet())
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("scooter still in use");
        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.IN_USE);
    }
}
