package pt.ua.tqs.workwheels.vehicle;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pt.ua.tqs.workwheels.AccessTestSupport.operator;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pt.ua.tqs.workwheels.WebSecurityTest;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.NotFoundException;

@WebMvcTest(VehicleController.class)
@WebSecurityTest
class VehicleControllerTest {

    private static final String SC_020_AT_HUB_1 = """
            {"code": "SC-020", "hubId": 1}""";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private VehicleService service;

    @Test
    void registerReturns201WithLocationAndTheNewScooter() throws Exception {
        when(service.register(any()))
                .thenReturn(new VehicleDto(5L, "SC-020", "WH-A", VehicleStatus.AVAILABLE, 100));

        mvc.perform(post("/api/vehicles").with(operator())
                        .contentType(MediaType.APPLICATION_JSON).content(SC_020_AT_HUB_1))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/vehicles/5"))
                .andExpect(jsonPath("$.code").value("SC-020"))
                .andExpect(jsonPath("$.status").value("AVAILABLE"));
    }

    @Test
    void registerAtAFullHubReturns409WithTheReason() throws Exception {
        when(service.register(any())).thenThrow(new BusinessRuleException("hub full"));

        mvc.perform(post("/api/vehicles").with(operator())
                        .contentType(MediaType.APPLICATION_JSON).content(SC_020_AT_HUB_1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("hub full"));
    }

    @Test
    void registerAtAnUnknownHubReturns404() throws Exception {
        when(service.register(any())).thenThrow(new NotFoundException("hub not found"));

        mvc.perform(post("/api/vehicles").with(operator())
                        .contentType(MediaType.APPLICATION_JSON).content(SC_020_AT_HUB_1))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("hub not found"));
    }

    @Test
    void registerWithAnInvalidCodeReturns422() throws Exception {
        mvc.perform(post("/api/vehicles").with(operator()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code": "scooter 1", "hubId": 1}"""))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("code: must match \"SC-\\d{3}\""));
    }

    @Test
    void registerWithoutHubReturns422() throws Exception {
        mvc.perform(post("/api/vehicles").with(operator()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code": "SC-020"}"""))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("hubId: must not be null"));
    }

    @Test
    void concurrentDuplicateRegistrationReturns409() throws Exception {
        when(service.register(any())).thenThrow(new DataIntegrityViolationException("duplicate key"));

        mvc.perform(post("/api/vehicles").with(operator())
                        .contentType(MediaType.APPLICATION_JSON).content(SC_020_AT_HUB_1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("conflicting data, please retry"));
    }

    @Test
    void listAvailableReturns200WithTheScooterCodeAndBattery() throws Exception {
        when(service.listAvailableAt(1L))
                .thenReturn(List.of(new VehicleDto(5L, "SC-020", "WH-A", VehicleStatus.AVAILABLE, 80)));

        mvc.perform(get("/api/hubs/1/vehicles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("SC-020"))
                .andExpect(jsonPath("$[0].batteryLevel").value(80));
    }

    @Test
    void listAvailableAtAnUnknownHubReturns404() throws Exception {
        when(service.listAvailableAt(99L)).thenThrow(new NotFoundException("hub not found"));

        mvc.perform(get("/api/hubs/99/vehicles"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("hub not found"));
    }
}
