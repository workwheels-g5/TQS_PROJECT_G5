package pt.ua.tqs.workwheels.hub;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of PUT /api/hubs/{id}. The code identifies the hub and is not editable. */
public record UpdateHubRequest(
        @NotBlank @Size(max = Hub.MAX_NAME_LENGTH) String name,
        @NotNull @Min(Hub.MIN_CAPACITY) Integer capacity) {
}
