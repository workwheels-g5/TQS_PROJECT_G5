package pt.ua.tqs.workwheels.maintenance;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pt.ua.tqs.workwheels.common.OpenApiConfiguration;

/**
 * Operators and admins only (see SecurityConfiguration). Errors: 404 unknown ticket or scooter, 409 business rule
 * (detail says which), 422 invalid body.
 */
@Tag(name = "Maintenance tickets", description = "Open tickets by SLA deadline; opened, assigned and closed by the operators")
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
                    + "overdue tickets are flagged. With mine=true, only the tickets assigned to the caller.")
    @ApiResponse(responseCode = "200", description = "Open tickets, most urgent first")
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token")
    @ApiResponse(responseCode = "403", description = "The caller is not an operator or admin")
    @GetMapping
    public List<TicketDto> openTickets(
            @Parameter(description = "Only the tickets assigned to the caller") @RequestParam(defaultValue = "false")
            boolean mine,
            Authentication caller) {
        return mine ? service.openTicketsOf(caller.getName()) : service.openTickets();
    }

    @SecurityRequirement(name = OpenApiConfiguration.BEARER_AUTH)
    @Operation(summary = "Open a maintenance ticket by hand",
            description = "The deadline follows the priority (R12: NORMAL 24 h, CRITICAL 4 h). The scooter goes to "
                    + "MAINTENANCE, as with a fault (R10); one on a trip goes when the trip ends.")
    @ApiResponse(responseCode = "201", description = "Ticket OPEN")
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token")
    @ApiResponse(responseCode = "403", description = "The caller is not an operator or admin")
    @ApiResponse(responseCode = "404", description = "No scooter with this code")
    @ApiResponse(responseCode = "409", description = "The scooter already has an open ticket, or it is retired")
    @ApiResponse(responseCode = "422", description = "Missing scooter or reason, or unknown priority")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketDto open(@Valid @RequestBody OpenTicketRequest request) {
        return service.open(request.vehicleCode(), request.reason(), request.toPriority());
    }

    @SecurityRequirement(name = OpenApiConfiguration.BEARER_AUTH)
    @Operation(summary = "Assign a maintenance ticket to a technician",
            description = "The technician is an OPERATOR account; an open ticket can be handed to another one.")
    @ApiResponse(responseCode = "200", description = "Ticket assigned")
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token")
    @ApiResponse(responseCode = "403", description = "The caller is not an operator or admin")
    @ApiResponse(responseCode = "404", description = "No ticket with this id")
    @ApiResponse(responseCode = "409", description = "The ticket is already closed, or the account is not a technician")
    @ApiResponse(responseCode = "422", description = "Missing or invalid email")
    @PutMapping("/{id}/assignee")
    public TicketDto assign(@PathVariable Long id, @Valid @RequestBody AssignTicketRequest request) {
        return service.assign(id, request.technicianEmail());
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
