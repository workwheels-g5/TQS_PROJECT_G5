package pt.ua.tqs.workwheels.trip;

import java.time.Instant;

public record ReservationDto(
        Long id,
        Long vehicleId,
        String vehicleCode,
        String employeeEmail,
        ReservationStatus status,
        Instant reservedAt,
        Instant expiresAt) {

    static ReservationDto from(Reservation reservation) {
        return new ReservationDto(reservation.getId(), reservation.getVehicle().getId(),
                reservation.getVehicle().getCode(), reservation.getEmployeeEmail(), reservation.getStatus(),
                reservation.getReservedAt(), reservation.getExpiresAt());
    }
}
