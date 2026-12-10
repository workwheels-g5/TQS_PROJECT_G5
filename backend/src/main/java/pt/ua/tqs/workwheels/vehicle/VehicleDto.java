package pt.ua.tqs.workwheels.vehicle;

public record VehicleDto(Long id, String code, String hubCode, VehicleStatus status, int batteryLevel) {

    static VehicleDto from(Vehicle vehicle) {
        String hubCode = vehicle.getHub() == null ? null : vehicle.getHub().getCode();
        return new VehicleDto(vehicle.getId(), vehicle.getCode(), hubCode, vehicle.getStatus(),
                vehicle.getBatteryLevel());
    }
}
