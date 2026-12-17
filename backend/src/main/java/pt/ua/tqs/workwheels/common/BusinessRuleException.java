package pt.ua.tqs.workwheels.common;

import java.util.Map;

/**
 * A business rule rejects the request (HTTP 409); the message is the reason shown to the user.
 * Optional properties are added to the problem detail (e.g. the hubs to try instead of a full one).
 */
public class BusinessRuleException extends RuntimeException {

    private final transient Map<String, Object> properties;

    public BusinessRuleException(String reason) {
        this(reason, Map.of());
    }

    public BusinessRuleException(String reason, Map<String, Object> properties) {
        super(reason);
        this.properties = Map.copyOf(properties);
    }

    public Map<String, Object> getProperties() {
        return properties;
    }
}
