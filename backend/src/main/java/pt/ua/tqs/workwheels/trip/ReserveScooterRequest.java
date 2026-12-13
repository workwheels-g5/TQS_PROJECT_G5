package pt.ua.tqs.workwheels.trip;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of POST /api/reservations. The email goes away with SCRUM-192, as in StartTripRequest. */
public record ReserveScooterRequest(
        @NotBlank @Email @Size(max = 255) String employeeEmail,
        @NotNull Long vehicleId) {
}
