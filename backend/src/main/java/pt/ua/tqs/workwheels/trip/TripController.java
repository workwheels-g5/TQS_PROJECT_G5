package pt.ua.tqs.workwheels.trip;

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

/**
 * The employee is the subject of the token. Errors are mapped by the common ApiExceptionHandler: 403 not your
 * trip, 404 not found, 409 business rule, 422 validation.
 */
@RestController
@RequestMapping("/api/trips")
public class TripController {

    private final TripService service;

    public TripController(TripService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<TripDto> start(Authentication caller, @Valid @RequestBody StartTripRequest request) {
        TripDto trip = service.start(caller.getName(), request);
        return ResponseEntity.created(URI.create("/api/trips/" + trip.id())).body(trip);
    }

    @PostMapping("/{id}/end")
    public TripDto end(@PathVariable Long id, Authentication caller, @Valid @RequestBody EndTripRequest request) {
        return service.end(id, caller.getName(), request);
    }

    /** The caller's ACTIVE trip, or 204 when there is none. */
    @GetMapping("/active")
    public ResponseEntity<TripDto> active(Authentication caller) {
        return service.active(caller.getName()).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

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
