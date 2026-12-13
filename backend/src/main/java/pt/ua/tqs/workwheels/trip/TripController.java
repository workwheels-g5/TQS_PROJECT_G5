package pt.ua.tqs.workwheels.trip;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pt.ua.tqs.workwheels.auth.Role;
import pt.ua.tqs.workwheels.common.OpenApiConfiguration;

/**
 * The employee is the subject of the token. Errors are mapped by the common ApiExceptionHandler: 403 not your
 * trip, 404 not found, 409 business rule, 422 validation.
 */
@Tag(name = "Trips", description = "Start and end a scooter trip (logged-in employees)")
@RestController
@RequestMapping("/api/trips")
public class TripController {

    private final TripService service;

    public TripController(TripService service) {
        this.service = service;
    }

    @SecurityRequirement(name = OpenApiConfiguration.BEARER_AUTH)
    @Operation(summary = "Start a trip", description = "Starts a trip of the logged-in employee. R11 safety checklist confirmed, R2 between 07:00 and 20:00 (Lisbon), R8 one active trip per employee, R5 scooter AVAILABLE with battery >= 20 %.")
    @ApiResponse(responseCode = "201", description = "Trip started; Location has its URL")
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token")
    @ApiResponse(responseCode = "404", description = "No scooter with this id")
    @ApiResponse(responseCode = "409", description = "A business rule refused the trip (detail says which)")
    @ApiResponse(responseCode = "422", description = "Missing scooter")
    @PostMapping
    public ResponseEntity<TripDto> start(Authentication caller, @Valid @RequestBody StartTripRequest request) {
        TripDto trip = service.start(caller.getName(), request);
        return ResponseEntity.created(URI.create("/api/trips/" + trip.id())).body(trip);
    }

    @SecurityRequirement(name = OpenApiConfiguration.BEARER_AUTH)
    @Operation(summary = "End a trip at a hub", description = "Only the owner of the trip can end it. R7: the hub needs a free slot. When it is full the 409 problem detail lists nearestHubs, the closest hubs with free space.")
    @ApiResponse(responseCode = "200", description = "Trip completed; the scooter is AVAILABLE at the hub")
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token")
    @ApiResponse(responseCode = "403", description = "The trip belongs to another employee (not your trip)")
    @ApiResponse(responseCode = "404", description = "No trip or hub with this id")
    @ApiResponse(responseCode = "409", description = "Hub full (with nearestHubs) or trip already ended")
    @ApiResponse(responseCode = "422", description = "Missing hub")
    @PostMapping("/{id}/end")
    public TripDto end(@PathVariable Long id, Authentication caller, @Valid @RequestBody EndTripRequest request) {
        return service.end(id, caller.getName(), request);
    }

    /** The caller's ACTIVE trip, or 204 when there is none. */
    @SecurityRequirement(name = OpenApiConfiguration.BEARER_AUTH)
    @Operation(summary = "Get the active trip",
            description = "The ACTIVE trip of the logged-in employee, if there is one.")
    @ApiResponse(responseCode = "200", description = "The active trip")
    @ApiResponse(responseCode = "204", description = "The employee has no active trip", content = @Content)
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token")
    @GetMapping("/active")
    public ResponseEntity<TripDto> active(Authentication caller) {
        return service.active(caller.getName()).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @SecurityRequirement(name = OpenApiConfiguration.BEARER_AUTH)
    @Operation(summary = "Get a trip",
            description = "One trip by id, active or completed. Employees only see their own; operators and admins see any.")
    @ApiResponse(responseCode = "200", description = "The trip")
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token")
    @ApiResponse(responseCode = "403", description = "The trip belongs to another employee (not your trip)")
    @ApiResponse(responseCode = "404", description = "No trip with this id")
    @GetMapping("/{id}")
    public TripDto get(@PathVariable Long id, Authentication caller) {
        return service.get(id, caller.getName(), roleOf(caller));
    }

    /** The highest of the roles that matter here; anything else reads as EMPLOYEE. */
    private static Role roleOf(Authentication caller) {
        Set<String> authorities = caller.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        if (authorities.contains("ROLE_ADMIN")) {
            return Role.ADMIN;
        }
        return authorities.contains("ROLE_OPERATOR") ? Role.OPERATOR : Role.EMPLOYEE;
    }
}
