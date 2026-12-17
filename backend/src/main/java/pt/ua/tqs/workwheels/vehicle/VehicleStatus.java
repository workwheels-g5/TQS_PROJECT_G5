package pt.ua.tqs.workwheels.vehicle;

/** Scooter lifecycle states (Product Specification, section 2.5). */
public enum VehicleStatus {
    AVAILABLE,
    INACTIVE,
    RESERVED,
    IN_USE,
    MAINTENANCE,
    RETIRED
}
