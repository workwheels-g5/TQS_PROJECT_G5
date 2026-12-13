package pt.ua.tqs.workwheels.auth;

import java.util.Arrays;
import java.util.Optional;

/** What an account may do. New accounts are EMPLOYEE; only an ADMIN can change the role of another account. */
public enum Role {
    EMPLOYEE,
    OPERATOR,
    CLIENT_MANAGER,
    ADMIN;

    /** The role with exactly this name (upper case), if there is one. */
    public static Optional<Role> parse(String name) {
        return Arrays.stream(values()).filter(role -> role.name().equals(name)).findFirst();
    }
}
