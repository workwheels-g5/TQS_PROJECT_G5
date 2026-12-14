package pt.ua.tqs.workwheels.trip;

import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import pt.ua.tqs.workwheels.auth.Role;

/** The role that decides what a caller may read, the same for trips and reservations. */
final class CallerRole {

    private CallerRole() {
    }

    /** The highest of the roles that matter here; anything else reads as EMPLOYEE. */
    static Role of(Authentication caller) {
        Set<String> authorities = caller.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        if (authorities.contains("ROLE_ADMIN")) {
            return Role.ADMIN;
        }
        return authorities.contains("ROLE_OPERATOR") ? Role.OPERATOR : Role.EMPLOYEE;
    }
}
