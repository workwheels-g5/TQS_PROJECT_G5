package pt.ua.tqs.workwheels.hub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.data.Offset.offset;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import pt.ua.tqs.workwheels.common.BusinessRuleException;

class HubTest {

    @Test
    void trimsCodeAndName() {
        Hub hub = new Hub("  LAB ", " Laboratório ", 6);

        assertThat(hub.getCode()).isEqualTo("LAB");
        assertThat(hub.getName()).isEqualTo("Laboratório");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejectsMissingCode(String code) {
        assertThatThrownBy(() -> new Hub(code, "Laboratório", 6)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void acceptsCodeOf32CharactersAndRejects33() {
        assertThat(new Hub("A".repeat(32), "Laboratório", 6).getCode()).hasSize(32);
        assertThatThrownBy(() -> new Hub("A".repeat(33), "Laboratório", 6))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void acceptsCapacityOneAndRejectsZero() {
        assertThat(new Hub("LAB", "Laboratório", 1).getCapacity()).isEqualTo(1);
        assertThatThrownBy(() -> new Hub("LAB", "Laboratório", 0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updateChangesNameAndCapacityButNotCode() {
        Hub hub = new Hub("LAB", "Laboratório", 6);

        hub.update("Laboratório Central", 10, 3);

        assertThat(hub.getCode()).isEqualTo("LAB");
        assertThat(hub.getName()).isEqualTo("Laboratório Central");
        assertThat(hub.getCapacity()).isEqualTo(10);
    }

    @Test
    void capacityCanBeLoweredToExactlyTheDockedScooters() {
        Hub hub = new Hub("LAB", "Laboratório", 6);

        hub.update("Laboratório", 4, 4);

        assertThat(hub.getCapacity()).isEqualTo(4);
    }

    @Test
    void capacityBelowTheDockedScootersIsRejectedAndNothingChanges() {
        Hub hub = new Hub("LAB", "Laboratório", 6);

        assertThatThrownBy(() -> hub.update("Outro nome", 3, 4))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("4 scooters");
        assertThat(hub.getName()).isEqualTo("Laboratório");
        assertThat(hub.getCapacity()).isEqualTo(6);
    }

    @Test
    void distanceBetweenTwoLocatedHubsIsInMetres() {
        Hub gate = new Hub("GATE", "Portaria", 10, 40.6280, -8.6560);
        Hub admin = new Hub("ADMIN", "Edifício Administrativo", 12, 40.6290, -8.6568);

        assertThat(gate.distanceInMetresTo(admin)).hasValueCloseTo(129.0, offset(2.0));
    }

    @Test
    void distanceIsUnknownWhenAHubHasNoCoordinates() {
        Hub gate = new Hub("GATE", "Portaria", 10, 40.6280, -8.6560);
        Hub lab = new Hub("LAB", "Laboratório", 6);

        assertThat(gate.distanceInMetresTo(lab)).isEmpty();
        assertThat(lab.distanceInMetresTo(gate)).isEmpty();
    }
}
