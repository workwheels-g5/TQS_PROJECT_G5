package pt.ua.tqs.workwheels.maintenance;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pt.ua.tqs.workwheels.common.OpenApiConfiguration;

/** Operators and admins only (see SecurityConfiguration). Errors: 404 unknown ticket, 409 already closed, 422 no intervention. */
@Tag(name = "Maintenance tickets", description = "Open tickets by SLA deadline; the technician closes them")
@RestController
@RequestMapping("/api/operator/tickets")
public class TicketController {

    private final TicketService service;

    public TicketController(TicketService service) {
        this.service = service;
    }

    @SecurityRequirement(name = OpenApiConfiguration.BEARER_AUTH)
    @Operation(summary = "List the open maintenance tickets",
            description = "R12: least time left to the SLA deadline first (critical 4 h, normal 24 h); "
                    + "overdue tickets are flagged.")
    @ApiResponse(responseCode = "200", description = "Open tickets, most urgent first")
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token")
    @ApiResponse(responseCode = "403", description = "The caller is not an operator or admin")
    @GetMapping
    public List<TicketDto> openTickets() {
        return service.openTickets();
    }

    @SecurityRequirement(name = OpenApiConfiguration.BEARER_AUTH)
    @Operation(summary = "Close a maintenance ticket",
            description = "Records the intervention and the closing time (repair time for the KPIs). The scooter "
                    + "is AVAILABLE again at its hub; a reservation made before the fault, if still active, ends. "
                    + "Refused while the scooter is still on a trip: it goes to MAINTENANCE when the trip ends, "
                    + "and the ticket is closed then.")
    @ApiResponse(responseCode = "200", description = "Ticket CLOSED")
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token")
    @ApiResponse(responseCode = "403", description = "The caller is not an operator or admin")
    @ApiResponse(responseCode = "404", description = "No ticket with this id")
    @ApiResponse(responseCode = "409", description = "The ticket is already closed, or the scooter is still in use")
    @ApiResponse(responseCode = "422", description = "Missing intervention, or longer than 255 characters")
    @PostMapping("/{id}/close")
    public TicketDto close(@PathVariable Long id, @Valid @RequestBody CloseTicketRequest request) {
        return service.close(id, request.intervention());
    }
}
