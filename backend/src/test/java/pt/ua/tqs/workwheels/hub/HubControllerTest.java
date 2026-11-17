package pt.ua.tqs.workwheels.hub;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(HubController.class)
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
}
