package pt.ua.tqs.workwheels.telemetry;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * MQTT adapter: subscribes to the telemetry topic and hands each valid message to the {@link TelemetryPort}.
 * Invalid messages are logged and dropped, so one bad message never stops the subscription.
 * If the broker is not reachable at startup, it retries in the background instead of failing the application.
 */
@Component
@ConditionalOnProperty(prefix = "workwheels.mqtt", name = "enabled", havingValue = "true")
public class MqttTelemetryAdapter implements SmartLifecycle, MqttCallbackExtended {

    private static final Logger log = LoggerFactory.getLogger(MqttTelemetryAdapter.class);
    private static final int QOS_AT_LEAST_ONCE = 1;
    private static final long RETRY_SECONDS = 5;

    private final TelemetryPort telemetry;
    private final JsonMapper json;
    private final MqttProperties properties;
    private final ScheduledExecutorService retries = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "mqtt-connect");
        thread.setDaemon(true);
        return thread;
    });

    private MqttClient client;
    private volatile boolean running;

    public MqttTelemetryAdapter(TelemetryPort telemetry, JsonMapper json, MqttProperties properties) {
        this.telemetry = telemetry;
        this.json = json;
        this.properties = properties;
    }

    @Override
    public void start() {
        try {
            client = new MqttClient(properties.url(), properties.clientId(), new MemoryPersistence());
            client.setCallback(this);
        } catch (MqttException e) {
            throw new IllegalStateException("Invalid MQTT configuration: " + properties.url(), e);
        }
        running = true;
        retries.execute(this::connect);
    }

    private void connect() {
        if (!running) {
            return;
        }
        MqttConnectOptions options = new MqttConnectOptions();
        options.setAutomaticReconnect(true);
        options.setCleanSession(true);
        try {
            client.connect(options);
        } catch (MqttException e) {
            log.warn("MQTT broker {} not reachable ({}); retrying in {} s", properties.url(), e.getMessage(),
                    RETRY_SECONDS);
            retries.schedule(this::connect, RETRY_SECONDS, TimeUnit.SECONDS);
        }
    }

    /** Called on the first connection and after every automatic reconnection: (re)subscribe. */
    @Override
    public void connectComplete(boolean reconnect, String serverUri) {
        try {
            client.subscribe(
                    properties.telemetryTopic(), QOS_AT_LEAST_ONCE);

            client.subscribe(
                    properties.eventsTopic(), QOS_AT_LEAST_ONCE);

            log.info("Subscribed to {} and {} on {}",
                    properties.telemetryTopic(),
                    properties.eventsTopic(),
                    serverUri);

        } catch (MqttException e) {
            log.error("Could not subscribe to MQTT topics", e);
        }
    }

    @Override
    public void messageArrived(String topic, MqttMessage message) {
        handle(topic, message.getPayload());
    }

    void handle(String topic, byte[] payload) {
        try {
            if (topic.endsWith("/events")) {
                FaultEvent event = json.readValue(
                        payload, FaultEvent.class);

                telemetry.receiveFault(event);

            } else if (topic.endsWith("/telemetry")) {
                TelemetryReading reading = json.readValue(
                        payload, TelemetryReading.class);

                telemetry.receive(reading);

            } else {
                log.warn("Unknown MQTT topic {} ignored", topic);
            }

        } catch (JacksonException | IllegalArgumentException e) {
            log.warn("Invalid message on {} dropped: {}",
                    topic, e.getMessage());

            log.debug("Payload: {}",
                    new String(payload, StandardCharsets.UTF_8));
        }
    }

    @Override
    public void connectionLost(Throwable cause) {
        log.warn("MQTT connection lost; reconnecting", cause);
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken token) {
        // this adapter only subscribes
    }

    @Override
    public void stop() {
        running = false;
        retries.shutdownNow();
        if (client == null) {
            return;
        }
        try {
            if (client.isConnected()) {
                client.disconnect();
            }
            client.close();
        } catch (MqttException e) {
            log.warn("Error closing the MQTT client", e);
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }
}
