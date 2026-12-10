package pt.ua.tqs.workwheels.telemetry;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Connection to the MQTT broker where the fleet simulator publishes telemetry. */
@ConfigurationProperties("workwheels.mqtt")
public record MqttProperties(
        boolean enabled,
        String url,
        String clientId,
        String telemetryTopic,
        String eventsTopic
) {
}
