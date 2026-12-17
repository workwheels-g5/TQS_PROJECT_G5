package pt.ua.tqs.workwheels.maintenance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pt.ua.tqs.workwheels.AccessTestSupport.operator;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import pt.ua.tqs.workwheels.MutableClock;
import pt.ua.tqs.workwheels.TestClockConfiguration;
import pt.ua.tqs.workwheels.TestcontainersConfiguration;
import pt.ua.tqs.workwheels.telemetry.FaultEvent;
import pt.ua.tqs.workwheels.telemetry.TelemetryPort;

/** Full stack on PostgreSQL: the tickets are opened by telemetry, as in production (SCRUM-35). */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, TestClockConfiguration.class})
class TicketApiIT {

    private static final Instant FIVE = Instant.parse("2026-12-01T05:00:00Z");
    private static final Instant EIGHT = Instant.parse("2026-12-01T08:00:00Z");
    private static final Instant NINE = Instant.parse("2026-12-01T09:00:00Z");
    private static final Instant TEN = Instant.parse("2026-12-01T10:00:00Z");
    private static final String RUI = "rui.tech@altamar.example";
    private static final String INES = "ines.tech@altamar.example";
    private static final String CARLOS = "carlos.rider@altamar.example";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    @Autowired
    private TelemetryPort telemetry;

    @BeforeEach
    void emptyFleet() {
        clock.reset();
        for (String table : List.of("reservation", "trip", "maintenance_ticket", "vehicle")) {
            jdbc.execute("DELETE FROM " + table);
        }
        jdbc.update("DELETE FROM employee WHERE email IN (?, ?, ?)", RUI, INES, CARLOS);
    }

    @Test
    void openTicketsAreListedMostUrgentFirstWithTheOverdueOnesFlagged() throws Exception {
        long recent = faultAt("SC-001", "AVAILABLE", EIGHT);
        long late = faultAt("SC-002", "AVAILABLE", FIVE);
        long done = faultAt("SC-003", "AVAILABLE", FIVE);
        close(done, "Battery swapped").andExpect(status().isOk());

        mvc.perform(get("/api/operator/tickets").with(operator()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(late))
                .andExpect(jsonPath("$[0].overdue").value(true))
                .andExpect(jsonPath("$[0].hubCode").value("GATE"))
                .andExpect(jsonPath("$[1].id").value(recent))
                .andExpect(jsonPath("$[1].overdue").value(false))
                .andExpect(jsonPath("$[1].dueAt").value("2026-12-01T12:00:00Z"));
    }

    @Test
    void closingReturnsTheScooterToTheFleetAndStoresTheRepairTime() throws Exception {
        long ticket = faultAt("SC-001", "AVAILABLE", NINE);
        assertThat(scooterStatus("SC-001")).isEqualTo("MAINTENANCE");
        clock.setInstant(NINE.plusSeconds(90 * 60));

        close(ticket, "Brake sensor replaced")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"))
                .andExpect(jsonPath("$.closedAt").value("2026-12-01T10:30:00Z"))
                .andExpect(jsonPath("$.repairMinutes").value(90));

        assertThat(scooterStatus("SC-001")).isEqualTo("AVAILABLE");
        assertThat(jdbc.queryForObject("SELECT intervention FROM maintenance_ticket WHERE id = ?", String.class,
                ticket)).isEqualTo("Brake sensor replaced");
        assertThat(jdbc.queryForObject("SELECT EXTRACT(EPOCH FROM closed_at - opened_at) / 60 "
                + "FROM maintenance_ticket WHERE id = ?", Long.class, ticket)).isEqualTo(90L);
    }

    @Test
    void closingPutsTheScooterBackAmongTheAvailableOnesAtItsHub() throws Exception {
        long ticket = faultAt("SC-001", "AVAILABLE", NINE);
        long gate = jdbc.queryForObject("SELECT id FROM hub WHERE code = 'GATE'", Long.class);

        close(ticket, "Brake sensor replaced").andExpect(status().isOk());

        mvc.perform(get("/api/hubs/" + gate + "/vehicles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("SC-001"));
    }

    @Test
    void closingTheTicketOfAScooterInUseIsRefusedAndTheTicketStaysOpen() throws Exception {
        long ticket = faultAt("SC-001", "IN_USE", NINE);

        close(ticket, "Brake sensor replaced")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("scooter still in use"));

        assertThat(scooterStatus("SC-001")).isEqualTo("IN_USE");
        assertThat(jdbc.queryForObject("SELECT status FROM maintenance_ticket WHERE id = ?", String.class, ticket))
                .isEqualTo("OPEN");
    }

    @Test
    void closingEndsTheReservationMadeBeforeTheFaultSoTheScooterIsFreeForEveryone() throws Exception {
        reserved("SC-001", TEN);
        long ticket = faultAt("SC-001", "RESERVED", TEN.plusSeconds(60));
        assertThat(scooterStatus("SC-001")).isEqualTo("MAINTENANCE");
        clock.setInstant(TEN.plusSeconds(5 * 60));

        close(ticket, "Brake sensor replaced").andExpect(status().isOk());

        assertThat(scooterStatus("SC-001")).isEqualTo("AVAILABLE");
        assertThat(jdbc.queryForObject("SELECT status FROM reservation WHERE employee_email = 'ines@altamar.example'",
                String.class)).isEqualTo("CANCELLED");
    }

    @Test
    void closingTwiceIsRefusedWithTheReason() throws Exception {
        long ticket = faultAt("SC-001", "AVAILABLE", NINE);
        close(ticket, "Brake sensor replaced").andExpect(status().isOk());

        close(ticket, "Battery swapped")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("ticket already closed"));
    }

    @Test
    void twoOperatorsCannotCloseTheSameTicketAtOnce() throws Exception {
        long ticket = faultAt("SC-001", "AVAILABLE", NINE);

        assertThat(together(() -> close(ticket, "Brake sensor replaced"), () -> close(ticket, "Battery swapped")))
                .containsExactlyInAnyOrder(200, 409);
    }

    @Test
    void closingAnUnknownTicketIs404() throws Exception {
        close(999_999L, "Battery swapped").andExpect(status().isNotFound());
    }

    @Test
    void anEmployeeCannotCloseATicket() throws Exception {
        long ticket = faultAt("SC-001", "AVAILABLE", NINE);

        mvc.perform(post("/api/operator/tickets/" + ticket + "/close")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_EMPLOYEE")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"intervention\": \"Battery swapped\"}"))
                .andExpect(status().isForbidden());
        assertThat(scooterStatus("SC-001")).isEqualTo("MAINTENANCE");
    }

    @Test
    void theListAndTheClosingAreDocumentedWithTheTokenAndTheRefusals() throws Exception {
        mvc.perform(get("/api/docs"))
                .andExpect(jsonPath("$.paths['/api/operator/tickets'].get.security[0]", hasKey("bearerAuth")))
                .andExpect(jsonPath("$.paths['/api/operator/tickets'].get.responses", hasKey("403")))
                .andExpect(jsonPath("$.paths['/api/operator/tickets/{id}/close'].post.security[0]",
                        hasKey("bearerAuth")))
                .andExpect(jsonPath("$.paths['/api/operator/tickets/{id}/close'].post.responses", hasKey("409")));
    }

    @Test
    void openingByHandTakesTheScooterOutOfTheFleetWithA24HourDeadline() throws Exception {
        addScooter("SC-001");

        openByHand("SC-001", "NORMAL")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.priority").value("NORMAL"))
                .andExpect(jsonPath("$.openedAt").value("2026-12-01T10:00:00Z"))
                .andExpect(jsonPath("$.dueAt").value("2026-12-02T10:00:00Z"));

        assertThat(scooterStatus("SC-001")).isEqualTo("MAINTENANCE");
    }

    @Test
    void aCriticalTicketOpenedByHandIsDueIn4Hours() throws Exception {
        addScooter("SC-001");

        openByHand("SC-001", "CRITICAL").andExpect(status().isCreated())
                .andExpect(jsonPath("$.dueAt").value("2026-12-01T14:00:00Z"));
    }

    @Test
    void openingByHandIsRefusedWhenTheScooterAlreadyHasAnOpenTicket() throws Exception {
        faultAt("SC-001", "AVAILABLE", NINE);

        openByHand("SC-001", "NORMAL")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("scooter already has an open ticket"));
    }

    @Test
    void twoOperatorsCannotOpenTicketsByHandForTheSameScooterAtOnce() throws Exception {
        addScooter("SC-001");

        assertThat(together(() -> openByHand("SC-001", "NORMAL"), () -> openByHand("SC-001", "CRITICAL")))
                .containsExactlyInAnyOrder(201, 409);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM maintenance_ticket", Integer.class)).isEqualTo(1);
    }

    @Test
    void openingByHandForAnUnknownScooterIs404() throws Exception {
        openByHand("SC-999", "NORMAL").andExpect(status().isNotFound());
    }

    @Test
    void anAssignedTicketShowsAmongTheTechniciansOwnTickets() throws Exception {
        addEmployee(RUI, "OPERATOR");
        addEmployee(INES, "OPERATOR");
        long ticket = faultAt("SC-001", "AVAILABLE", NINE);
        faultAt("SC-002", "AVAILABLE", NINE);

        assign(ticket, "Rui.Tech@altamar.example")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignedTo").value(RUI));

        mvc.perform(get("/api/operator/tickets").param("mine", "true").with(technician(RUI)))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].vehicleCode").value("SC-001"));
        mvc.perform(get("/api/operator/tickets").param("mine", "true").with(technician(INES)))
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/operator/tickets").with(technician(INES)))
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void assigningToAnAccountThatIsNotATechnicianIsRefused() throws Exception {
        addEmployee(CARLOS, "EMPLOYEE");
        long ticket = faultAt("SC-001", "AVAILABLE", NINE);

        assign(ticket, CARLOS)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("not a technician"));
    }

    @Test
    void assigningIsRefusedOnceTheTicketIsDone() throws Exception {
        addEmployee(RUI, "OPERATOR");
        long ticket = faultAt("SC-001", "AVAILABLE", NINE);
        close(ticket, "Brake sensor replaced").andExpect(status().isOk());

        assign(ticket, RUI)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("ticket already closed"));
    }

    @Test
    void theTechniciansAreTheOperatorAccounts() throws Exception {
        addEmployee(RUI, "OPERATOR");
        addEmployee(CARLOS, "EMPLOYEE");

        mvc.perform(get("/api/operator/technicians").with(operator()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].email", hasItem(RUI)))
                .andExpect(jsonPath("$[*].email", not(hasItem(CARLOS))));
    }

    @Test
    void openingByHandAssigningAndTheTechniciansAreDocumented() throws Exception {
        mvc.perform(get("/api/docs"))
                .andExpect(jsonPath("$.paths['/api/operator/tickets'].post.responses", hasKey("409")))
                .andExpect(jsonPath("$.paths['/api/operator/tickets/{id}/assignee'].put.security[0]",
                        hasKey("bearerAuth")))
                .andExpect(jsonPath("$.paths['/api/operator/technicians'].get.responses", hasKey("403")));
    }

    private void addScooter(String code) {
        jdbc.update("INSERT INTO vehicle (code, hub_id, status, battery_level) "
                + "SELECT ?, id, 'AVAILABLE', 80 FROM hub WHERE code = 'GATE'", code);
    }

    private void addEmployee(String email, String role) {
        jdbc.update("INSERT INTO employee (name, email, password_hash, department, role) "
                + "VALUES ('Test', ?, 'not-a-hash', 'Manutenção', ?)", email, role);
    }

    private ResultActions openByHand(String code, String priority) throws Exception {
        return mvc.perform(post("/api/operator/tickets").with(operator()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"vehicleCode\": \"%s\", \"reason\": \"Guiador solto\", \"priority\": \"%s\"}"
                        .formatted(code, priority)));
    }

    private ResultActions assign(long ticket, String email) throws Exception {
        return mvc.perform(put("/api/operator/tickets/" + ticket + "/assignee").with(operator())
                .contentType(MediaType.APPLICATION_JSON).content("{\"technicianEmail\": \"" + email + "\"}"));
    }

    /** A logged-in operator whose token carries this email, as TokenService issues it. */
    private static RequestPostProcessor technician(String email) {
        return jwt().jwt(token -> token.subject(email)).authorities(new SimpleGrantedAuthority("ROLE_OPERATOR"));
    }

    /** The scooter, RESERVED at the GATE hub, has an employee's reservation made at that time (10 minutes, R6). */
    private void reserved(String code, Instant at) {
        jdbc.update("INSERT INTO vehicle (code, hub_id, status, battery_level) "
                + "SELECT ?, id, 'RESERVED', 80 FROM hub WHERE code = 'GATE'", code);
        jdbc.update("INSERT INTO reservation (vehicle_id, employee_email, status, reserved_at, expires_at) "
                + "SELECT id, 'ines@altamar.example', 'ACTIVE', ?, ? FROM vehicle WHERE code = ?",
                Timestamp.from(at), Timestamp.from(at.plusSeconds(10 * 60)), code);
    }

    /**
     * The scooter reports a fault at that time; returns the ticket id. Unless it already exists, it is added to the
     * GATE hub in the given state (an IN_USE scooter is out of any hub).
     */
    private long faultAt(String code, String scooterStatus, Instant at) {
        jdbc.update("INSERT INTO vehicle (code, hub_id, status, battery_level) "
                + "SELECT ?, CASE WHEN ? = 'IN_USE' THEN NULL ELSE id END, ?, 80 FROM hub WHERE code = 'GATE' "
                + "ON CONFLICT (code) DO NOTHING", code, scooterStatus, scooterStatus);
        telemetry.receiveFault(new FaultEvent(code, at, "FAULT", "BRAKE_SENSOR"));
        return jdbc.queryForObject("SELECT m.id FROM maintenance_ticket m JOIN vehicle v ON v.id = m.vehicle_id "
                + "WHERE v.code = ? AND m.status = 'OPEN'", Long.class, code);
    }

    private ResultActions close(long ticket, String intervention) throws Exception {
        return mvc.perform(post("/api/operator/tickets/" + ticket + "/close").with(operator())
                .contentType(MediaType.APPLICATION_JSON).content("{\"intervention\": \"" + intervention + "\"}"));
    }

    private String scooterStatus(String code) {
        return jdbc.queryForObject("SELECT status FROM vehicle WHERE code = ?", String.class, code);
    }

    private List<Integer> together(Callable<ResultActions> one, Callable<ResultActions> other) throws Exception {
        var executor = Executors.newFixedThreadPool(2);
        try {
            List<Integer> statuses = new ArrayList<>();
            for (Future<ResultActions> result : executor.invokeAll(List.of(one, other), 20, TimeUnit.SECONDS)) {
                statuses.add(result.get().andReturn().getResponse().getStatus());
            }
            return statuses;
        } finally {
            executor.shutdownNow();
        }
    }
}
