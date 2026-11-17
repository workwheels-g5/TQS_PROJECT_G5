package pt.ua.tqs.workwheels.hub;

public record HubDto(Long id, String code, String name, int capacity) {

    static HubDto from(Hub hub) {
        return new HubDto(hub.getId(), hub.getCode(), hub.getName(), hub.getCapacity());
    }
}
