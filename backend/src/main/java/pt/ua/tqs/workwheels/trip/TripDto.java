package pt.ua.tqs.workwheels.trip;

import java.time.Instant;
import pt.ua.tqs.workwheels.hub.Hub;

public record TripDto(
        Long id,
        String vehicleCode,
        String employeeEmail,
        String startHubCode,
        String endHubCode,
        TripStatus status,
        Instant startedAt,
        Instant endedAt) {

    static TripDto from(Trip trip) {
        return new TripDto(trip.getId(), trip.getVehicle().getCode(), trip.getEmployeeEmail(),
                codeOf(trip.getStartHub()), codeOf(trip.getEndHub()), trip.getStatus(), trip.getStartedAt(),
                trip.getEndedAt());
    }

    private static String codeOf(Hub hub) {
        return hub == null ? null : hub.getCode();
    }
}
