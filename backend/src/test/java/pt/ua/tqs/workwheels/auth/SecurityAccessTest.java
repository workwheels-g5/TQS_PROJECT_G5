package pt.ua.tqs.workwheels.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Locale;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import pt.ua.tqs.workwheels.MutableClock;
import pt.ua.tqs.workwheels.WebSecurityTest;
import pt.ua.tqs.workwheels.common.NotFoundException;
import pt.ua.tqs.workwheels.hub.HubController;
import pt.ua.tqs.workwheels.hub.HubService;
import pt.ua.tqs.workwheels.trip.ReservationController;
import pt.ua.tqs.workwheels.trip.ReservationService;
import pt.ua.tqs.workwheels.trip.TripController;
import pt.ua.tqs.workwheels.trip.TripService;
import pt.ua.tqs.workwheels.vehicle.VehicleController;
import pt.ua.tqs.workwheels.vehicle.VehicleService;

/**
 * Who may call what (SCRUM-25). The tokens are real: issued by TokenService and checked by the HS256 decoder.
 * Allowed callers send an empty body, so they are stopped by validation (422) after the security check.
 */
@WebMvcTest({HubController.class, VehicleController.class, TripController.class, ReservationController.class,
        AuthController.class, AdminEmployeeController.class})
@WebSecurityTest
class SecurityAccessTest {

    private static final String OTHER_SECRET = "another-secret-that-is-at-least-32-bytes!";
    private static final int UNPROCESSABLE = 422;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtProperties properties;

    @Autowired
    private MutableClock clock;

    @MockitoBean
    private HubService hubs;

    @MockitoBean
    private VehicleService vehicles;

    @MockitoBean
    private TripService trips;

    @MockitoBean
    private ReservationService reservations;

    @MockitoBean
    private AuthService auth;

    @MockitoBean
    private RoleService roles;

    @AfterEach
    void resetTheClock() {
        clock.reset();
    }

    private String tokenFor(Role role) {
        return tokenFor(new TokenService(properties, clock), role);
    }

    private static String tokenFor(TokenService tokens, Role role) {
        Employee employee = new Employee("Ana Silva", role.name().toLowerCase(Locale.ROOT) + "@altamar.example",
                "$2a$04$hash", "HR");
        employee.changeRole(role);
        return tokens.issue(employee);
    }

    private static MockHttpServletRequestBuilder request(HttpMethod method, String path) {
        return switch (method.name()) {
            case "POST" -> post(path);
            case "PUT" -> put(path);
            case "PATCH" -> patch(path);
            default -> get(path);
        };
    }

    private ResultActions call(HttpMethod method, String path, String token) throws Exception {
        MockHttpServletRequestBuilder builder = request(method, path).contentType(MediaType.APPLICATION_JSON)
                .content("{}");
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(builder);
    }

    private static Stream<Arguments> protectedEndpoints() {
        Stream<Arguments> operatorEndpoints = Stream.of(
                        Arguments.of(HttpMethod.POST, "/api/hubs"),
                        Arguments.of(HttpMethod.PUT, "/api/hubs/1"),
                        Arguments.of(HttpMethod.POST, "/api/vehicles"));
        return Stream.concat(operatorEndpoints, Stream.of(Arguments.of(HttpMethod.PATCH,
                "/api/admin/employees/1/role")));
    }

    private static Stream<Arguments> operatorEndpoints() {
        return protectedEndpoints().filter(args -> !args.get()[1].toString().startsWith("/api/admin"));
    }

    private static Stream<Arguments> adminEndpoints() {
        return protectedEndpoints().filter(args -> args.get()[1].toString().startsWith("/api/admin"));
    }

    @ParameterizedTest
    @MethodSource("protectedEndpoints")
    void withoutATokenTheAnswerIs401WithAProblemDetail(HttpMethod method, String path) throws Exception {
        call(method, path, null)
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail").value("authentication required"));
    }

    @ParameterizedTest
    @MethodSource("operatorEndpoints")
    void anEmployeeIsRefusedOnOperatorEndpoints(HttpMethod method, String path) throws Exception {
        assertForbidden(call(method, path, tokenFor(Role.EMPLOYEE)));
    }

    @ParameterizedTest
    @MethodSource("operatorEndpoints")
    void aClientManagerIsRefusedOnOperatorEndpoints(HttpMethod method, String path) throws Exception {
        assertForbidden(call(method, path, tokenFor(Role.CLIENT_MANAGER)));
    }

    @ParameterizedTest
    @MethodSource("operatorEndpoints")
    void anOperatorIsAllowedOnOperatorEndpoints(HttpMethod method, String path) throws Exception {
        call(method, path, tokenFor(Role.OPERATOR)).andExpect(status().is(UNPROCESSABLE));
    }

    @ParameterizedTest
    @MethodSource("operatorEndpoints")
    void anAdminIsAllowedOnOperatorEndpoints(HttpMethod method, String path) throws Exception {
        call(method, path, tokenFor(Role.ADMIN)).andExpect(status().is(UNPROCESSABLE));
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"EMPLOYEE", "OPERATOR", "CLIENT_MANAGER"})
    void onlyTheAdminMayChangeRoles(Role role) throws Exception {
        assertForbidden(call(HttpMethod.PATCH, "/api/admin/employees/1/role", tokenFor(role)));
    }

    @ParameterizedTest
    @MethodSource("adminEndpoints")
    void theAdminMayChangeRoles(HttpMethod method, String path) throws Exception {
        call(method, path, tokenFor(Role.ADMIN)).andExpect(status().is(UNPROCESSABLE));
    }

    @Test
    void anyOtherAdminPathIsForTheAdminOnly() throws Exception {
        assertForbidden(call(HttpMethod.GET, "/api/admin/anything", tokenFor(Role.OPERATOR)));
    }

    @Test
    void anOperatorPathIsForOperatorsAndAdmins() throws Exception {
        assertForbidden(call(HttpMethod.GET, "/api/operator/anything", tokenFor(Role.EMPLOYEE)));
        call(HttpMethod.GET, "/api/operator/anything", tokenFor(Role.OPERATOR)).andExpect(status().isNotFound());
        call(HttpMethod.GET, "/api/operator/anything", tokenFor(Role.ADMIN)).andExpect(status().isNotFound());
    }

    @Test
    void anyOtherPathNeedsOnlyALoggedInUser() throws Exception {
        call(HttpMethod.GET, "/api/unknown", null).andExpect(status().isUnauthorized());
        call(HttpMethod.GET, "/api/unknown", tokenFor(Role.EMPLOYEE)).andExpect(status().isNotFound());
    }

    @Test
    void registerAndLoginNeedNoToken() throws Exception {
        call(HttpMethod.POST, "/api/auth/register", null).andExpect(status().is(UNPROCESSABLE));
        call(HttpMethod.POST, "/api/auth/login", null).andExpect(status().is(UNPROCESSABLE));
    }

    @Test
    void listingAndReadingHubsNeedNoToken() throws Exception {
        call(HttpMethod.GET, "/api/hubs", null).andExpect(status().isOk());
        when(hubs.getHub(1L)).thenThrow(new NotFoundException("hub 1 not found"));
        call(HttpMethod.GET, "/api/hubs/1", null).andExpect(status().isNotFound());
    }

    private static Stream<Arguments> tripEndpoints() {
        return Stream.of(
                Arguments.of(HttpMethod.POST, "/api/trips"),
                Arguments.of(HttpMethod.POST, "/api/trips/7/end"),
                Arguments.of(HttpMethod.GET, "/api/trips/7"),
                Arguments.of(HttpMethod.GET, "/api/trips/active"));
    }

    @ParameterizedTest
    @MethodSource("tripEndpoints")
    void tripsAreNotPublicAnymore(HttpMethod method, String path) throws Exception {
        call(method, path, null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("authentication required"));
    }

    @ParameterizedTest
    @MethodSource("tripEndpoints")
    void everyRoleIsLetThroughOnTripEndpoints(HttpMethod method, String path) throws Exception {
        for (Role role : Role.values()) {
            int status = call(method, path, tokenFor(role)).andReturn().getResponse().getStatus();
            assertThat(status).as("%s %s as %s", method, path, role).isNotIn(401, 403);
        }
    }

    private static Stream<Arguments> reservationEndpoints() {
        return Stream.of(
                Arguments.of(HttpMethod.POST, "/api/reservations"),
                Arguments.of(HttpMethod.POST, "/api/reservations/5/cancel"),
                Arguments.of(HttpMethod.GET, "/api/reservations/5"),
                Arguments.of(HttpMethod.GET, "/api/reservations/active"));
    }

    @ParameterizedTest
    @MethodSource("reservationEndpoints")
    void reservationsAreNotPublicAnymore(HttpMethod method, String path) throws Exception {
        call(method, path, null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("authentication required"));
    }

    @ParameterizedTest
    @MethodSource("reservationEndpoints")
    void everyRoleIsLetThroughOnReservationEndpoints(HttpMethod method, String path) throws Exception {
        for (Role role : Role.values()) {
            int status = call(method, path, tokenFor(role)).andReturn().getResponse().getStatus();
            assertThat(status).as("%s %s as %s", method, path, role).isNotIn(401, 403);
        }
    }

    @Test
    void aTokenSignedWithAnotherSecretIs401() throws Exception {
        TokenService forger = new TokenService(new JwtProperties(OTHER_SECRET, properties.ttl()), clock);

        call(HttpMethod.POST, "/api/hubs", tokenFor(forger, Role.ADMIN))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("authentication required"));
    }

    @Test
    void anExpiredTokenIs401() throws Exception {
        String token = tokenFor(Role.OPERATOR);
        clock.setInstant(MutableClock.DEFAULT_NOW.plus(properties.ttl()).plusSeconds(1));

        call(HttpMethod.POST, "/api/hubs", token)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("authentication required"));
    }

    @Test
    void aTokenIsStillValidJustBeforeItExpires() throws Exception {
        String token = tokenFor(Role.OPERATOR);
        clock.setInstant(MutableClock.DEFAULT_NOW.plus(properties.ttl()).minusSeconds(1));

        call(HttpMethod.POST, "/api/hubs", token).andExpect(status().is(UNPROCESSABLE));
    }

    @Test
    void aTokenFromAnotherIssuerIs401() throws Exception {
        call(HttpMethod.POST, "/api/hubs", TestJwt.signed(properties, clock, "someone-else", "ADMIN"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void garbageInTheBearerHeaderIs401() throws Exception {
        call(HttpMethod.POST, "/api/hubs", "not.a.jwt").andExpect(status().isUnauthorized());
    }

    @Test
    void aTokenOfARoleTheServerDoesNotKnowIsRefused() throws Exception {
        call(HttpMethod.POST, "/api/hubs", TestJwt.signed(properties, clock, TokenService.ISSUER, "SUPERUSER"))
                .andExpect(status().isForbidden());
    }

    private static void assertForbidden(ResultActions result) throws Exception {
        result.andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.detail").value("access denied"));
    }
}
