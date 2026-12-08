package pt.ua.tqs.workwheels.trip;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/trips. The employee email goes away once login exists (SCRUM-24): it will come from the token.
 * A missing checklistConfirmed counts as not confirmed (R11).
 */
public record StartTripRequest(
        @NotBlank @Email @Size(max = 255) String employeeEmail,
        @NotNull Long vehicleId,
        boolean checklistConfirmed) {
}
