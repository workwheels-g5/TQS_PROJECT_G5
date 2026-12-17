package pt.ua.tqs.workwheels.maintenance;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /api/operator/tickets/{id}/close: what the technician did, e.g. "Battery swapped". */
public record CloseTicketRequest(@NotBlank @Size(max = 255) String intervention) {
}
