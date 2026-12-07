package pt.ua.tqs.workwheels.hub;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of POST /api/hubs. Invalid values are answered with 422. */
public record RegisterHubRequest(
        @NotBlank @Size(max = Hub.MAX_CODE_LENGTH) String code,
        @NotBlank @Size(max = Hub.MAX_NAME_LENGTH) String name,
        @NotNull @Min(Hub.MIN_CAPACITY) Integer capacity) {
}
