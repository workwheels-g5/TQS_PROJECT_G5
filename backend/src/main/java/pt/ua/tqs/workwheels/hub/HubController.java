package pt.ua.tqs.workwheels.hub;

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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pt.ua.tqs.workwheels.common.OpenApiConfiguration;

/** Errors are mapped by the common ApiExceptionHandler: 404 not found, 409 business rule, 422 validation. */
@Tag(name = "Hubs", description = "Parking hubs of the campus where scooters are docked")
@RestController
@RequestMapping("/api/hubs")
public class HubController {

    private final HubService service;

    public HubController(HubService service) {
        this.service = service;
    }

    @Operation(summary = "List the hubs", description = "All hubs with their capacity, sorted by name.")
    @ApiResponse(responseCode = "200", description = "The hubs")
    @GetMapping
    public List<HubDto> listHubs() {
        return service.listHubs();
    }

    @Operation(summary = "Get a hub", description = "One hub by id.")
    @ApiResponse(responseCode = "200", description = "The hub")
    @ApiResponse(responseCode = "404", description = "No hub with this id")
    @GetMapping("/{id}")
    public HubDto getHub(@PathVariable Long id) {
        return service.getHub(id);
    }

    @SecurityRequirement(name = OpenApiConfiguration.BEARER_AUTH)
    @Operation(summary = "Register a hub", description = "Operator registers a new hub; the code is unique.")
    @ApiResponse(responseCode = "201", description = "Hub created; Location has its URL")
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token")
    @ApiResponse(responseCode = "403", description = "The caller is not an operator or admin")
    @ApiResponse(responseCode = "409", description = "A hub with this code already exists")
    @ApiResponse(responseCode = "422", description = "Invalid code, name or capacity (capacity >= 1)")
    @PostMapping
    public ResponseEntity<HubDto> registerHub(@Valid @RequestBody RegisterHubRequest request) {
        HubDto created = service.registerHub(request);
        return ResponseEntity.created(URI.create("/api/hubs/" + created.id())).body(created);
    }

    @SecurityRequirement(name = OpenApiConfiguration.BEARER_AUTH)
    @Operation(summary = "Edit a hub", description = "Changes the name and capacity; the capacity cannot drop below the scooters docked there.")
    @ApiResponse(responseCode = "200", description = "Hub updated")
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token")
    @ApiResponse(responseCode = "403", description = "The caller is not an operator or admin")
    @ApiResponse(responseCode = "404", description = "No hub with this id")
    @ApiResponse(responseCode = "409", description = "Capacity below the scooters docked at the hub")
    @ApiResponse(responseCode = "422", description = "Invalid name or capacity")
    @PutMapping("/{id}")
    public HubDto updateHub(@PathVariable Long id, @Valid @RequestBody UpdateHubRequest request) {
        return service.updateHub(id, request);
    }
}
