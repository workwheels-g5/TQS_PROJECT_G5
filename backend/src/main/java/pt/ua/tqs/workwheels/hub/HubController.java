package pt.ua.tqs.workwheels.hub;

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

/** Errors are mapped by the common ApiExceptionHandler: 404 not found, 409 business rule, 422 validation. */
@RestController
@RequestMapping("/api/hubs")
public class HubController {

    private final HubService service;

    public HubController(HubService service) {
        this.service = service;
    }

    @GetMapping
    public List<HubDto> listHubs() {
        return service.listHubs();
    }


    @GetMapping("/{id}")
    public HubDto getHub(@PathVariable Long id) {
        return service.getHub(id);
    }

    @PostMapping
    public ResponseEntity<HubDto> registerHub(@Valid @RequestBody RegisterHubRequest request) {
        HubDto created = service.registerHub(request);
        return ResponseEntity.created(URI.create("/api/hubs/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public HubDto updateHub(@PathVariable Long id, @Valid @RequestBody UpdateHubRequest request) {
        return service.updateHub(id, request);
    }
}
