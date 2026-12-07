package pt.ua.tqs.workwheels.vehicle;

import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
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
}
