package pt.ua.tqs.workwheels.trip;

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
@RestController
@RequestMapping("/api/trips")
public class TripController {

    private final TripService service;

    public TripController(TripService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<TripDto> start(@Valid @RequestBody StartTripRequest request) {
        TripDto trip = service.start(request);
        return ResponseEntity.created(URI.create("/api/trips/" + trip.id())).body(trip);
    }

    @PostMapping("/{id}/end")
    public TripDto end(@PathVariable Long id, @Valid @RequestBody EndTripRequest request) {
        return service.end(id, request);
    }

    @GetMapping("/{id}")
    public TripDto get(@PathVariable Long id) {
        return service.get(id);
    }
}
