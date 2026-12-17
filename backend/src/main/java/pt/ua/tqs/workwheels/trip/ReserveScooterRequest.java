package pt.ua.tqs.workwheels.trip;

import jakarta.validation.constraints.NotNull;

/** Body of POST /api/reservations. The employee is the one of the token, not part of the body. */
public record ReserveScooterRequest(@NotNull Long vehicleId) {
}
