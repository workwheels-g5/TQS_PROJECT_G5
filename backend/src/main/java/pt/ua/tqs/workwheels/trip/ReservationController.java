package pt.ua.tqs.workwheels.trip;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pt.ua.tqs.workwheels.common.OpenApiConfiguration;

/**
 * The employee is the subject of the token. Errors are mapped by the common ApiExceptionHandler: 403 not your
 * reservation, 404 not found, 409 business rule, 422 validation.
 */
@Tag(name = "Reservations", description = "Hold a scooter for 10 minutes (logged-in employees)")
@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService service;

    public ReservationController(ReservationService service) {
        this.service = service;
    }

    @SecurityRequirement(name = OpenApiConfiguration.BEARER_AUTH)
    @Operation(summary = "Reserve a scooter", description = "Reserves for the logged-in employee. R6 held for 10 minutes, R2 between 07:00 and 19:15 (Lisbon), R8 one active reservation or trip per employee, R5 scooter AVAILABLE with battery >= 20 %, R3 department below its quota. Starting a trip on the scooter uses the reservation.")
    @ApiResponse(responseCode = "201", description = "Scooter RESERVED until expiresAt; Location has the reservation URL")
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token")
    @ApiResponse(responseCode = "404", description = "No scooter with this id")
    @ApiResponse(responseCode = "409", description = "A business rule refused the reservation (detail says which)")
    @ApiResponse(responseCode = "422", description = "Missing scooter")
    @PostMapping
    public ResponseEntity<ReservationDto> reserve(Authentication caller,
            @Valid @RequestBody ReserveScooterRequest request) {
        ReservationDto reservation = service.reserve(caller.getName(), request.vehicleId());
        return ResponseEntity.created(URI.create("/api/reservations/" + reservation.id())).body(reservation);
    }

    @SecurityRequirement(name = OpenApiConfiguration.BEARER_AUTH)
    @Operation(summary = "Cancel a reservation", description = "Only the owner can cancel it, while it is ACTIVE. The scooter returns to AVAILABLE.")
    @ApiResponse(responseCode = "200", description = "Reservation CANCELLED")
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token")
    @ApiResponse(responseCode = "403", description = "The reservation belongs to another employee (not your reservation)")
    @ApiResponse(responseCode = "404", description = "No reservation with this id")
    @ApiResponse(responseCode = "409", description = "The reservation is no longer active")
    @PostMapping("/{id}/cancel")
    public ReservationDto cancel(@PathVariable Long id, Authentication caller) {
        return service.cancel(id, caller.getName());
    }

    /** The caller's ACTIVE reservation, or 204 when there is none. */
    @SecurityRequirement(name = OpenApiConfiguration.BEARER_AUTH)
    @Operation(summary = "Get the active reservation",
            description = "The ACTIVE reservation of the logged-in employee, if there is one.")
    @ApiResponse(responseCode = "200", description = "The active reservation")
    @ApiResponse(responseCode = "204", description = "The employee has no active reservation", content = @Content)
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token")
    @GetMapping("/active")
    public ResponseEntity<ReservationDto> active(Authentication caller) {
        return service.active(caller.getName()).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @SecurityRequirement(name = OpenApiConfiguration.BEARER_AUTH)
    @Operation(summary = "Get a reservation", description = "One reservation by id: ACTIVE, FULFILLED (the trip started), EXPIRED or CANCELLED. Employees only see their own; operators and admins see any.")
    @ApiResponse(responseCode = "200", description = "The reservation")
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token")
    @ApiResponse(responseCode = "403", description = "The reservation belongs to another employee (not your reservation)")
    @ApiResponse(responseCode = "404", description = "No reservation with this id")
    @GetMapping("/{id}")
    public ReservationDto get(@PathVariable Long id, Authentication caller) {
        return service.get(id, caller.getName(), CallerRole.of(caller));
    }
}
