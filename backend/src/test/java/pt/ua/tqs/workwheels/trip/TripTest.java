package pt.ua.tqs.workwheels.trip;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.hub.Hub;
import pt.ua.tqs.workwheels.vehicle.Vehicle;

class TripTest {

    private static final Instant TEN = Instant.parse("2026-12-01T10:00:00Z");

    private final Hub warehouseA = new Hub("WH-A", "Armazém A", 8);
    private final Hub production = new Hub("PROD", "Produção", 15);
    private final Vehicle scooter = Vehicle.registerAt("SC-001", warehouseA);

    @Test
    void aNewTripIsActiveAndRemembersWhereAndWhenItStarted() {
        Trip trip = Trip.start(scooter, "ana@altamar.example", warehouseA, TEN);

        assertThat(trip.getStatus()).isEqualTo(TripStatus.ACTIVE);
        assertThat(trip.getStartHub()).isSameAs(warehouseA);
        assertThat(trip.getStartedAt()).isEqualTo(TEN);
        assertThat(trip.getEndHub()).isNull();
        assertThat(trip.getEndedAt()).isNull();
    }

    @Test
    void endingATripCompletesItAtTheDestination() {
        Trip trip = Trip.start(scooter, "ana@altamar.example", warehouseA, TEN);

        trip.end(production, TEN.plusSeconds(420));

        assertThat(trip.getStatus()).isEqualTo(TripStatus.COMPLETED);
        assertThat(trip.getEndHub()).isSameAs(production);
        assertThat(trip.getEndedAt()).isEqualTo(TEN.plusSeconds(420));
    }

    @Test
    void aCompletedTripCannotEndAgain() {
        Trip trip = Trip.start(scooter, "ana@altamar.example", warehouseA, TEN);
        trip.end(production, TEN.plusSeconds(420));

        assertThatThrownBy(() -> trip.end(warehouseA, TEN.plusSeconds(600)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("trip already ended");
        assertThat(trip.getEndHub()).isSameAs(production);
    }
}
