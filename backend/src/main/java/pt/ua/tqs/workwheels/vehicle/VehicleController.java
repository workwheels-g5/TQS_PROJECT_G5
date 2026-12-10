package pt.ua.tqs.workwheels.vehicle;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Scooters", description = "Scooter fleet")
@RestController
public class VehicleController {

    private final VehicleService service;

    public VehicleController(VehicleService service) {
        this.service = service;
    }

    @Operation(summary = "Register a scooter at a hub", description = "The scooter starts AVAILABLE with a full battery at a hub with a free slot (code SC-nnn, unique).")
    @ApiResponse(responseCode = "201", description = "Scooter registered; Location has its URL")
    @ApiResponse(responseCode = "404", description = "No hub with this id")
    @ApiResponse(responseCode = "409", description = "Duplicate code or hub full")
    @ApiResponse(responseCode = "422", description = "Invalid code (SC-nnn) or missing hub")
    @PostMapping("/api/vehicles")
    public ResponseEntity<VehicleDto> register(@Valid @RequestBody RegisterVehicleRequest request) {
        VehicleDto created = service.register(request);
        return ResponseEntity.created(URI.create("/api/vehicles/" + created.id())).body(created);
    }
}
