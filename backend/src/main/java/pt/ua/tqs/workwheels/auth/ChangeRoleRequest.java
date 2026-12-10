package pt.ua.tqs.workwheels.auth;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;

/** Body of PATCH /api/admin/employees/{id}/role. A missing or unknown role is answered with 422. */
public record ChangeRoleRequest(@NotBlank String role) {

    @AssertTrue(message = "unknown role")
    boolean isKnownRole() {
        return role == null || role.isBlank() || Role.parse(role).isPresent();
    }

    Role toRole() {
        return Role.parse(role).orElseThrow();
    }
}
