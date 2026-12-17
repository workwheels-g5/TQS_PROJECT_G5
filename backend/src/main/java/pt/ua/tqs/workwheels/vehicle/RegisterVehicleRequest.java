package pt.ua.tqs.workwheels.vehicle;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record RegisterVehicleRequest(
        @NotNull @Pattern(regexp = "SC-\\d{3}") String code,
        @NotNull Long hubId) {
}
