package pt.ua.tqs.workwheels.vehicle;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class VehicleController {

    private final VehicleService service;

    public VehicleController(VehicleService service) {
        this.service = service;
    }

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
