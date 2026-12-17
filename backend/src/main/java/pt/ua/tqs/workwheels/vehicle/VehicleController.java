package pt.ua.tqs.workwheels.vehicle;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import pt.ua.tqs.workwheels.common.OpenApiConfiguration;

@Tag(name = "Scooters", description = "Scooter fleet")
@RestController
public class VehicleController {

    private final VehicleService service;

    public VehicleController(VehicleService service) {
        this.service = service;
    }

    @SecurityRequirement(name = OpenApiConfiguration.BEARER_AUTH)
    @Operation(summary = "Register a scooter at a hub", description = "The scooter starts AVAILABLE with a full battery at a hub with a free slot (code SC-nnn, unique).")
    @ApiResponse(responseCode = "201", description = "Scooter registered; Location has its URL")
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token")
    @ApiResponse(responseCode = "403", description = "The caller is not an operator or admin")
    @ApiResponse(responseCode = "404", description = "No hub with this id")
    @ApiResponse(responseCode = "409", description = "Duplicate code or hub full")
    @ApiResponse(responseCode = "422", description = "Invalid code (SC-nnn) or missing hub")
    @PostMapping("/api/vehicles")
    public ResponseEntity<VehicleDto> register(@Valid @RequestBody RegisterVehicleRequest request) {
        VehicleDto created = service.register(request);
        return ResponseEntity.created(URI.create("/api/vehicles/" + created.id())).body(created);
    }

    /** The path variable is {id} because the SLO1 alert and dashboard filter on this exact URI pattern. */
    @GetMapping("/api/hubs/{id}/vehicles")
    public List<VehicleDto> listAvailableAt(@PathVariable Long id) {
        return service.listAvailableAt(id);
    }
}
