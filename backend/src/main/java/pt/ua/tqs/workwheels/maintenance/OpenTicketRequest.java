package pt.ua.tqs.workwheels.maintenance;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/operator/tickets: the scooter, what is wrong with it and the priority, NORMAL (24 h) or
 * CRITICAL (4 h). A missing field or an unknown priority is answered with 422.
 */
public record OpenTicketRequest(
        @NotBlank @Size(max = 32) String vehicleCode,
        @NotBlank @Size(max = 100) String reason,
        @NotBlank @Pattern(regexp = "NORMAL|CRITICAL", message = "must be NORMAL or CRITICAL") String priority) {

    MaintenancePriority toPriority() {
        return MaintenancePriority.valueOf(priority);
    }
}
