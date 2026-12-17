package pt.ua.tqs.workwheels.trip;

import jakarta.validation.constraints.NotNull;

/**
 * Body of POST /api/trips. The employee is the one of the token (SCRUM-192), not part of the body.
 * A missing checklistConfirmed counts as not confirmed (R11).
 */
public record StartTripRequest(@NotNull Long vehicleId, boolean checklistConfirmed) {
}
