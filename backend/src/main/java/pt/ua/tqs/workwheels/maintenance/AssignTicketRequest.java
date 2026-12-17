package pt.ua.tqs.workwheels.maintenance;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of PUT /api/operator/tickets/{id}/assignee: the email of the technician (an OPERATOR account). */
public record AssignTicketRequest(@NotBlank @Email @Size(max = 255) String technicianEmail) {
}
