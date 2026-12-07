package pt.ua.tqs.workwheels.maintenance;

import java.time.Duration;

/** R12: deadline to resolve a maintenance ticket. */
public enum TicketPriority {
    NORMAL(Duration.ofHours(24)),
    CRITICAL(Duration.ofHours(4));

    private final Duration sla;

    TicketPriority(Duration sla) {
        this.sla = sla;
    }

    public Duration sla() {
        return sla;
    }
}
