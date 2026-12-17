package pt.ua.tqs.workwheels.maintenance;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import pt.ua.tqs.workwheels.auth.EmployeeDirectory.Technician;
import pt.ua.tqs.workwheels.common.OpenApiConfiguration;

/** Operators and admins only (see SecurityConfiguration): who maintenance tickets can be assigned to (SCRUM-36). */
@Tag(name = "Maintenance tickets")
@RestController
public class TechnicianController {

    private final TicketService service;

    public TechnicianController(TicketService service) {
        this.service = service;
    }

    @SecurityRequirement(name = OpenApiConfiguration.BEARER_AUTH)
    @Operation(summary = "List the technicians", description = "The OPERATOR accounts, by name.")
    @ApiResponse(responseCode = "200", description = "Technicians: name and email")
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token")
    @ApiResponse(responseCode = "403", description = "The caller is not an operator or admin")
    @GetMapping("/api/operator/technicians")
    public List<Technician> technicians() {
        return service.technicians();
    }
}
