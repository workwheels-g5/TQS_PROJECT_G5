package pt.ua.tqs.workwheels.trip;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import pt.ua.tqs.workwheels.WebSecurityTest;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.NotFoundException;

@WebMvcTest(ReservationController.class)
@WebSecurityTest
class ReservationControllerTest {

    private static final String INES = "ines@altamar.example";
    private static final Instant TEN = Instant.parse("2026-12-01T10:00:00Z");
    private static final ReservationDto ACTIVE = new ReservationDto(5L, 1L, "SC-001", INES,
            ReservationStatus.ACTIVE, TEN, TEN.plusSeconds(600));

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ReservationService service;

    @Test
    void reserveReturns201WithLocationAndTheExpiryTime() throws Exception {
        when(service.reserve(INES, 1L)).thenReturn(ACTIVE);

        reserve("{\"employeeEmail\": \"ines@altamar.example\", \"vehicleId\": 1}")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/reservations/5"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.vehicleCode").value("SC-001"))
                .andExpect(jsonPath("$.expiresAt").value("2026-12-01T10:10:00Z"));
    }

    @Test
    void reserveRefusedByARuleIs409WithTheReason() throws Exception {
        when(service.reserve(INES, 1L)).thenThrow(new BusinessRuleException("department quota"));

        reserve("{\"employeeEmail\": \"ines@altamar.example\", \"vehicleId\": 1}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("department quota"));
    }

    @Test
    void reserveWithAnInvalidEmailIs422AndDoesNotReachTheService() throws Exception {
        reserve("{\"employeeEmail\": \"not-an-email\", \"vehicleId\": 1}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("employeeEmail: must be a well-formed email address"));
        verifyNoInteractions(service);
    }

    @Test
    void reserveWithoutAScooterIs422() throws Exception {
        reserve("{\"employeeEmail\": \"ines@altamar.example\"}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("vehicleId: must not be null"));
    }

    @Test
    void getReturnsTheReservation() throws Exception {
        when(service.get(5L)).thenReturn(ACTIVE);

        mvc.perform(get("/api/reservations/5")).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void getUnknownReservationIs404() throws Exception {
        when(service.get(99L)).thenThrow(new NotFoundException("reservation 99 not found"));

        mvc.perform(get("/api/reservations/99")).andExpect(status().isNotFound());
    }

    private ResultActions reserve(String body) throws Exception {
        return mvc.perform(post("/api/reservations").contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
