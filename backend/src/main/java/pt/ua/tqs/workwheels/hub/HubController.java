package pt.ua.tqs.workwheels.hub;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
}
