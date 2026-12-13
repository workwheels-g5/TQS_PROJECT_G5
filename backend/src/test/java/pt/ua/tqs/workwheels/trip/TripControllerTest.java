package pt.ua.tqs.workwheels.trip;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pt.ua.tqs.workwheels.WebSecurityTest;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.NotFoundException;
import pt.ua.tqs.workwheels.hub.NearbyHubDto;

@WebMvcTest(TripController.class)
@WebSecurityTest
class TripControllerTest {

    private static final Instant TEN = Instant.parse("2026-12-01T10:00:00Z");
    private static final TripDto ACTIVE = new TripDto(7L, "SC-001", "ana@altamar.example", "WH-A", null,
            TripStatus.ACTIVE, TEN, null);
    private static final String START = """
            {"employeeEmail": "ana@altamar.example", "vehicleId": 1, "checklistConfirmed": true}""";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private TripService service;

    @Test
    void startReturns201WithLocationAndTheActiveTrip() throws Exception {
        when(service.start(any())).thenReturn(ACTIVE);

        mvc.perform(post("/api/trips").contentType(MediaType.APPLICATION_JSON).content(START))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/trips/7"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.startHubCode").value("WH-A"));
    }

    @Test
    void startRejectedByARuleIs409WithTheReason() throws Exception {
        when(service.start(any())).thenThrow(new BusinessRuleException("safety checklist not confirmed"));

        mvc.perform(post("/api/trips").contentType(MediaType.APPLICATION_JSON).content(START))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("safety checklist not confirmed"));
    }

    @Test
    void startWithAnInvalidEmailIs422AndDoesNotReachTheService() throws Exception {
        mvc.perform(post("/api/trips").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"employeeEmail": "not-an-email", "vehicleId": 1, "checklistConfirmed": true}"""))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("employeeEmail: must be a well-formed email address"));
        verifyNoInteractions(service);
    }

    @Test
    void startWithoutAScooterIs422() throws Exception {
        mvc.perform(post("/api/trips").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"employeeEmail": "ana@altamar.example", "checklistConfirmed": true}"""))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("vehicleId: must not be null"));
    }

    @Test
    void endReturnsTheCompletedTrip() throws Exception {
        when(service.end(eq(7L), any())).thenReturn(new TripDto(7L, "SC-001", "ana@altamar.example", "WH-A",
                "PROD", TripStatus.COMPLETED, TEN, TEN.plusSeconds(420)));

        mvc.perform(post("/api/trips/7/end").contentType(MediaType.APPLICATION_JSON).content("{\"hubId\": 3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.endHubCode").value("PROD"));
    }

    @Test
    void endAtAFullHubIs409WithTheNearestHubsWithFreeSpace() throws Exception {
        List<NearbyHubDto> nearest = List.of(new NearbyHubDto(2L, "ADMIN", "Edifício Administrativo", 12, 129L));
        when(service.end(eq(7L), any()))
                .thenThrow(new BusinessRuleException("hub full", Map.of("nearestHubs", nearest)));

        mvc.perform(post("/api/trips/7/end").contentType(MediaType.APPLICATION_JSON).content("{\"hubId\": 3}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("hub full"))
                .andExpect(jsonPath("$.nearestHubs[0].code").value("ADMIN"))
                .andExpect(jsonPath("$.nearestHubs[0].freeSlots").value(12))
                .andExpect(jsonPath("$.nearestHubs[0].distanceMetres").value(129));
    }

    @Test
    void endWithoutAHubIs422() throws Exception {
        mvc.perform(post("/api/trips/7/end").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("hubId: must not be null"));
    }

    @Test
    void getReturnsTheTrip() throws Exception {
        when(service.get(7L)).thenReturn(ACTIVE);

        mvc.perform(get("/api/trips/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicleCode").value("SC-001"));
    }

    @Test
    void unknownTripIs404() throws Exception {
        when(service.get(99L)).thenThrow(new NotFoundException("trip not found"));

        mvc.perform(get("/api/trips/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("trip not found"));
    }
}
