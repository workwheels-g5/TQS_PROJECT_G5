package pt.ua.tqs.workwheels.hub;

/** A hub with free slots near another one; the distance is null when a hub has no coordinates. */
public record NearbyHubDto(Long id, String code, String name, int freeSlots, Long distanceMetres) {
}
