package pt.ua.tqs.workwheels.trip;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Errors are mapped by the common ApiExceptionHandler: 404 not found, 409 business rule, 422 validation. */
@Tag(name = "Trips", description = "Start and end a scooter trip")
@RestController
@RequestMapping("/api/trips")
public class TripController {

    private final TripService service;

    public TripController(TripService service) {
        this.service = service;
    }

    @Operation(summary = "Start a trip", description = "R11 safety checklist confirmed, R2 between 07:00 and 20:00 (Lisbon), R8 one active trip per employee, R5 scooter AVAILABLE with battery >= 20 %.")
    @ApiResponse(responseCode = "201", description = "Trip started; Location has its URL")
    @ApiResponse(responseCode = "404", description = "No scooter with this id")
    @ApiResponse(responseCode = "409", description = "A business rule refused the trip (detail says which)")
    @ApiResponse(responseCode = "422", description = "Invalid email or missing scooter")
    @PostMapping
    public ResponseEntity<TripDto> start(@Valid @RequestBody StartTripRequest request) {
        TripDto trip = service.start(request);
        return ResponseEntity.created(URI.create("/api/trips/" + trip.id())).body(trip);
    }

    @Operation(summary = "End a trip at a hub", description = "R7: the hub needs a free slot. When it is full the 409 problem detail lists nearestHubs, the closest hubs with free space.")
    @ApiResponse(responseCode = "200", description = "Trip completed; the scooter is AVAILABLE at the hub")
    @ApiResponse(responseCode = "404", description = "No trip or hub with this id")
    @ApiResponse(responseCode = "409", description = "Hub full (with nearestHubs) or trip already ended")
    @ApiResponse(responseCode = "422", description = "Missing hub")
    @PostMapping("/{id}/end")
    public TripDto end(@PathVariable Long id, @Valid @RequestBody EndTripRequest request) {
        return service.end(id, request);
    }

    @Operation(summary = "Get a trip", description = "One trip by id, active or completed.")
    @ApiResponse(responseCode = "200", description = "The trip")
    @ApiResponse(responseCode = "404", description = "No trip with this id")
    @GetMapping("/{id}")
    public TripDto get(@PathVariable Long id) {
        return service.get(id);
    }
}
