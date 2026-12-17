package pt.ua.tqs.workwheels.maintenance;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pt.ua.tqs.workwheels.AccessTestSupport.operator;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import pt.ua.tqs.workwheels.WebSecurityTest;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.NotFoundException;

@WebMvcTest(TicketController.class)
@WebSecurityTest
class TicketControllerTest {

    private static final Instant NINE = Instant.parse("2026-12-01T09:00:00Z");
    private static final TicketDto OPEN = new TicketDto(5L, 7L, "SC-001", "WH-A", "BRAKE_SENSOR",
            MaintenancePriority.CRITICAL, MaintenanceStatus.OPEN, NINE, NINE.plusSeconds(4 * 3600), true,
            null, null, null);
    private static final TicketDto CLOSED = new TicketDto(5L, 7L, "SC-001", "WH-A", "BRAKE_SENSOR",
            MaintenancePriority.CRITICAL, MaintenanceStatus.CLOSED, NINE, NINE.plusSeconds(4 * 3600), false,
            NINE.plusSeconds(90 * 60), "Battery swapped", 90L);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private TicketService service;

    @Test
    void listReturnsTheOpenTicketsWithTheOverdueFlag() throws Exception {
        when(service.openTickets()).thenReturn(List.of(OPEN));

        mvc.perform(get("/api/operator/tickets").with(operator()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].vehicleCode").value("SC-001"))
                .andExpect(jsonPath("$[0].dueAt").value("2026-12-01T13:00:00Z"))
                .andExpect(jsonPath("$[0].overdue").value(true));
    }

    @Test
    void listingWithoutATokenIs401() throws Exception {
        mvc.perform(get("/api/operator/tickets")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void anEmployeeCannotListTheTickets() throws Exception {
        mvc.perform(get("/api/operator/tickets").with(role("EMPLOYEE"))).andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void closeReturnsTheClosedTicketWithTheRepairTime() throws Exception {
        when(service.close(5L, "Battery swapped")).thenReturn(CLOSED);

        close("{\"intervention\": \"Battery swapped\"}", operator())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"))
                .andExpect(jsonPath("$.intervention").value("Battery swapped"))
                .andExpect(jsonPath("$.repairMinutes").value(90));
    }

    @Test
    void anAdminCanAlsoCloseATicket() throws Exception {
        when(service.close(5L, "Battery swapped")).thenReturn(CLOSED);

        close("{\"intervention\": \"Battery swapped\"}", role("ADMIN")).andExpect(status().isOk());
    }

    @Test
    void closingWithoutATokenIs401() throws Exception {
        mvc.perform(post("/api/operator/tickets/5/close").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"intervention\": \"Battery swapped\"}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void anEmployeeCannotCloseATicket() throws Exception {
        close("{\"intervention\": \"Battery swapped\"}", role("EMPLOYEE")).andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void closingWithoutAnInterventionIs422AndDoesNotReachTheService() throws Exception {
        close("{}", operator())
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("intervention: must not be blank"));
        verifyNoInteractions(service);
    }

    @Test
    void closingWithABlankInterventionIs422() throws Exception {
        close("{\"intervention\": \"   \"}", operator()).andExpect(status().isUnprocessableContent());
        verifyNoInteractions(service);
    }

    @Test
    void closingAcceptsAnInterventionOf255Characters() throws Exception {
        String longest = "x".repeat(255);
        when(service.close(5L, longest)).thenReturn(CLOSED);

        close("{\"intervention\": \"" + longest + "\"}", operator()).andExpect(status().isOk());
        verify(service).close(5L, longest);
    }

    @Test
    void closingRefusesAnInterventionOf256Characters() throws Exception {
        close("{\"intervention\": \"" + "x".repeat(256) + "\"}", operator())
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("intervention: size must be between 0 and 255"));
        verifyNoInteractions(service);
    }

    @Test
    void closingAnUnknownTicketIs404() throws Exception {
        when(service.close(99L, "Battery swapped")).thenThrow(new NotFoundException("ticket 99 not found"));

        mvc.perform(post("/api/operator/tickets/99/close").with(operator()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"intervention\": \"Battery swapped\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("ticket 99 not found"));
    }

    @Test
    void closingAClosedTicketIs409WithTheReason() throws Exception {
        when(service.close(5L, "Battery swapped")).thenThrow(new BusinessRuleException("ticket already closed"));

        close("{\"intervention\": \"Battery swapped\"}", operator())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("ticket already closed"));
    }

    private ResultActions close(String body, RequestPostProcessor caller) throws Exception {
        return mvc.perform(post("/api/operator/tickets/5/close").with(caller)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static RequestPostProcessor role(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
}
