package pt.ua.tqs.workwheels.hub;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pt.ua.tqs.workwheels.AccessTestSupport.operator;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pt.ua.tqs.workwheels.WebSecurityTest;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.NotFoundException;

@WebMvcTest(HubController.class)
@WebSecurityTest
class HubControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private HubService service;

    @Test
    void getHubsReturnsJsonList() throws Exception {
        when(service.listHubs()).thenReturn(List.of(new HubDto(1L, "GATE", "Portaria", 10)));

        mvc.perform(get("/api/hubs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("GATE"))
                .andExpect(jsonPath("$[0].capacity").value(10));
    }

    @Test
    void registerReturns201WithLocation() throws Exception {
        when(service.registerHub(any())).thenReturn(new HubDto(6L, "LAB", "Laboratório", 6));

        mvc.perform(post("/api/hubs").with(operator()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"LAB\",\"name\":\"Laboratório\",\"capacity\":6}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/hubs/6"))
                .andExpect(jsonPath("$.id").value(6));
    }

    @Test
    void invalidBodyIs422AndDoesNotReachTheService() throws Exception {
        mvc.perform(post("/api/hubs").with(operator()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"\",\"name\":\"Laboratório\",\"capacity\":0}"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail", containsString("capacity")))
                .andExpect(jsonPath("$.detail", containsString("code")));
        verifyNoInteractions(service);
    }

    @Test
    void duplicateCodeIs409() throws Exception {
        when(service.registerHub(any())).thenThrow(new BusinessRuleException("a hub with code GATE already exists"));

        mvc.perform(post("/api/hubs").with(operator()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"GATE\",\"name\":\"Portaria 2\",\"capacity\":4}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("a hub with code GATE already exists"));
    }

    @Test
    void unknownHubIs404() throws Exception {
        when(service.getHub(99L)).thenThrow(new NotFoundException("hub 99 not found"));

        mvc.perform(get("/api/hubs/99")).andExpect(status().isNotFound());
    }

    @Test
    void updateReturnsTheUpdatedHub() throws Exception {
        when(service.updateHub(eq(4L), any())).thenReturn(new HubDto(4L, "WH-A", "Armazém A", 12));

        mvc.perform(put("/api/hubs/4").with(operator()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Armazém A\",\"capacity\":12}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capacity").value(12));
    }
}
