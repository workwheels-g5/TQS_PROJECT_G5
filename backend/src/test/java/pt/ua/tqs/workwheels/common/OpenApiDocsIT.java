package pt.ua.tqs.workwheels.common;

import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import pt.ua.tqs.workwheels.TestcontainersConfiguration;

/** The OpenAPI document is served under /api, so the frontend proxy and the VM expose it (SCRUM-311). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OpenApiDocsIT {

    @Autowired
    private MockMvc mvc;

    @Test
    void apiDocumentIsServedWithTheWorkWheelsTitle() throws Exception {
        mvc.perform(get("/api/docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").exists())
                .andExpect(jsonPath("$.info.title").value("WorkWheels API"));
    }

    @Test
    void everyEndpointIsDocumented() throws Exception {
        mvc.perform(get("/api/docs"))
                .andExpect(jsonPath("$.paths", hasKey("/api/hubs")))
                .andExpect(jsonPath("$.paths", hasKey("/api/hubs/{id}")))
                .andExpect(jsonPath("$.paths", hasKey("/api/vehicles")))
                .andExpect(jsonPath("$.paths", hasKey("/api/trips")))
                .andExpect(jsonPath("$.paths", hasKey("/api/trips/{id}")))
                .andExpect(jsonPath("$.paths", hasKey("/api/trips/{id}/end")))
                .andExpect(jsonPath("$.paths", hasKey("/api/trips/active")))
                .andExpect(jsonPath("$.paths", hasKey("/api/reservations")))
                .andExpect(jsonPath("$.paths", hasKey("/api/reservations/{id}")))
                .andExpect(jsonPath("$.paths", hasKey("/api/auth/register")))
                .andExpect(jsonPath("$.paths", hasKey("/api/auth/login")));
    }

    @Test
    void endingATripDocumentsTheHubFullConflict() throws Exception {
        mvc.perform(get("/api/docs"))
                .andExpect(jsonPath("$.paths['/api/trips/{id}/end'].post.summary").value("End a trip at a hub"))
                .andExpect(jsonPath("$.paths['/api/trips/{id}/end'].post.responses", hasKey("409")));
    }

    @Test
    void theActiveTripDocumentsBothTheTripAndTheEmptyAnswer() throws Exception {
        String responses = "$.paths['/api/trips/active'].get.responses";
        mvc.perform(get("/api/docs"))
                .andExpect(jsonPath(responses, hasKey("200")))
                .andExpect(jsonPath(responses + "['204']", not(hasKey("content"))));
    }

    @ParameterizedTest
    @CsvSource({"/api/trips, post", "/api/trips/active, get", "/api/trips/{id}, get", "/api/trips/{id}/end, post"})
    void tripOperationsDocumentTheTokenAndThe401(String path, String method) throws Exception {
        String operation = "$.paths['" + path + "']." + method;
        mvc.perform(get("/api/docs"))
                .andExpect(jsonPath(operation + ".security[0]", hasKey("bearerAuth")))
                .andExpect(jsonPath(operation + ".responses", hasKey("401")));
    }

    @ParameterizedTest
    @CsvSource({"/api/trips/{id}, get", "/api/trips/{id}/end, post"})
    void operationsOnOneTripDocumentTheNotYourTripRefusal(String path, String method) throws Exception {
        mvc.perform(get("/api/docs"))
                .andExpect(jsonPath("$.paths['" + path + "']." + method + ".responses", hasKey("403")));
    }

    @ParameterizedTest
    @CsvSource({"/api/reservations, post", "/api/reservations/{id}, get", "/api/reservations/active, get",
            "/api/reservations/{id}/cancel, post"})
    void reservationOperationsDocumentTheTokenAndThe401(String path, String method) throws Exception {
        String operation = "$.paths['" + path + "']." + method;
        mvc.perform(get("/api/docs"))
                .andExpect(jsonPath(operation + ".security[0]", hasKey("bearerAuth")))
                .andExpect(jsonPath(operation + ".responses", hasKey("401")));
    }

    @Test
    void onlyReadingAReservationDocumentsTheNotYourReservationRefusal() throws Exception {
        mvc.perform(get("/api/docs"))
                .andExpect(jsonPath("$.paths['/api/reservations/{id}'].get.responses", hasKey("403")))
                .andExpect(jsonPath("$.paths['/api/reservations'].post.responses", not(hasKey("403"))));
    }

    @Test
    void theBearerSchemeIsDeclaredForTheAuthorizeButton() throws Exception {
        mvc.perform(get("/api/docs"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.bearerFormat").value("JWT"));
    }

    @ParameterizedTest
    @CsvSource({"/api/hubs, post", "/api/hubs/{id}, put", "/api/vehicles, post",
            "/api/admin/employees/{id}/role, patch"})
    void protectedOperationsDocumentTheTokenAndTheRefusals(String path, String method) throws Exception {
        String operation = "$.paths['" + path + "']." + method;
        mvc.perform(get("/api/docs"))
                .andExpect(jsonPath(operation + ".security[0]", hasKey("bearerAuth")))
                .andExpect(jsonPath(operation + ".responses", hasKey("401")))
                .andExpect(jsonPath(operation + ".responses", hasKey("403")));
    }

    @Test
    void swaggerUiRedirectsToAPageUnderApi() throws Exception {
        mvc.perform(get("/api/docs/ui"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/api/docs/swagger-ui/**"));
    }

    @Test
    void swaggerUiPageIsServedUnderApi() throws Exception {
        mvc.perform(get("/api/docs/swagger-ui/index.html")).andExpect(status().isOk());
    }
}
