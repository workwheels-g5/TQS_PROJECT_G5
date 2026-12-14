package pt.ua.tqs.workwheels.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RoleTest {

    @Test
    void thereAreFourRoles() {
        assertThat(Role.values()).containsExactly(Role.EMPLOYEE, Role.OPERATOR, Role.CLIENT_MANAGER, Role.ADMIN);
    }

    @ParameterizedTest
    @ValueSource(strings = {"EMPLOYEE", "OPERATOR", "CLIENT_MANAGER", "ADMIN"})
    void parsesTheNameOfARole(String name) {
        assertThat(Role.parse(name)).contains(Role.valueOf(name));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "operator", "SUPERUSER", "ROLE_ADMIN"})
    void unknownNamesAreNotRoles(String name) {
        assertThat(Role.parse(name)).isEmpty();
    }

    @Test
    void nullIsNotARole() {
        assertThat(Role.parse(null)).isEmpty();
    }
}
