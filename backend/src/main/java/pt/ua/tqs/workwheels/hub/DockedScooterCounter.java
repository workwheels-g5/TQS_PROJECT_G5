package pt.ua.tqs.workwheels.hub;

/**
 * Tells how many scooters are docked at a hub. The hub module owns this port and the vehicle module
 * implements it, so the hub package does not depend on the vehicle package (which already depends on hubs).
 */
public interface DockedScooterCounter {

    long countDockedAt(Hub hub);
}
