package pt.ua.tqs.workwheels.trip;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import pt.ua.tqs.workwheels.MutableClock;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.hub.Hub;
import pt.ua.tqs.workwheels.vehicle.Vehicle;

class ReservationTest {

    private static final Instant TEN = MutableClock.DEFAULT_NOW;
    private static final Instant LIMIT = TEN.plus(Duration.ofMinutes(10));

    private final Reservation reservation = Reservation.hold(
            Vehicle.registerAt("SC-001", new Hub("GATE", "Portaria", 10)), "ines@altamar.example", TEN);

    @Test
    void aNewReservationIsActiveForTenMinutes() {
        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.ACTIVE);
        assertThat(reservation.getExpiresAt()).isEqualTo(LIMIT);
    }

    @Test
    void atExactlyTenMinutesItIsNotOverdue() {
        assertThat(reservation.isOverdueAt(LIMIT)).isFalse();
    }

    @Test
    void justAfterTenMinutesItIsOverdue() {
        assertThat(reservation.isOverdueAt(LIMIT.plusMillis(1))).isTrue();
    }

    @Test
    void aTripCanStartAtExactlyTenMinutes() {
        reservation.fulfil(LIMIT);

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.FULFILLED);
    }

    @Test
    void aTripCannotStartAfterTenMinutes() {
        Instant late = LIMIT.plusMillis(1);

        assertThatThrownBy(() -> reservation.fulfil(late))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("reservation expired");
        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.ACTIVE);
    }

    @Test
    void aFulfilledReservationIsNeverOverdueAndCannotExpire() {
        reservation.fulfil(TEN);

        assertThat(reservation.isOverdueAt(LIMIT.plusSeconds(60))).isFalse();
        assertThatThrownBy(reservation::expire).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void aCancelledReservationCannotBeUsedOrCancelledAgain() {
        reservation.cancel();

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CANCELLED);
        assertThatThrownBy(() -> reservation.fulfil(TEN)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(reservation::cancel)
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("reservation not active");
    }

    @Test
    void anExpiredReservationCannotBeUsed() {
        reservation.expire();

        assertThatThrownBy(() -> reservation.fulfil(TEN))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("reservation expired");
    }
}
