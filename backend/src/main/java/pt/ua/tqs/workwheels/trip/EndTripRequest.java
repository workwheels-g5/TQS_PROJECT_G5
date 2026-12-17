package pt.ua.tqs.workwheels.trip;

import jakarta.validation.constraints.NotNull;

/** Body of POST /api/trips/{id}/end: the hub where the scooter is docked. */
public record EndTripRequest(@NotNull Long hubId) {
}
