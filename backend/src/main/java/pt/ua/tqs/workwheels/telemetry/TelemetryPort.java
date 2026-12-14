package pt.ua.tqs.workwheels.telemetry;

/**
 * Entry point of fleet telemetry into the business logic.
 * Transport adapters (MQTT today) call it;
 * the business logic never depends on the transport.
 */
public interface TelemetryPort {

    void receive(TelemetryReading reading);

    void receiveFault(FaultEvent event);
}
