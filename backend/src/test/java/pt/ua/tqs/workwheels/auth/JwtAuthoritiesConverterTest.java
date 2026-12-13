package pt.ua.tqs.workwheels.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

class JwtAuthoritiesConverterTest {

    private final JwtAuthenticationConverter converter = SecurityConfiguration.jwtAuthenticationConverter();

    /** Spring Security also adds a FACTOR_BEARER authority to every bearer token: only the roles matter here. */
    private static List<String> rolesOf(AbstractAuthenticationToken authentication) {
        return authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_")).toList();
    }

    private static Jwt jwtWith(Map<String, Object> claims) {
        return new Jwt("token", Instant.now(), Instant.now().plusSeconds(60), Map.of("alg", "HS256"), claims);
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void theRoleClaimBecomesTheRolePrefixedAuthority(Role role) {
        var authentication = converter.convert(jwtWith(Map.of("sub", "ana@altamar.example", "role", role.name())));

        assertThat(rolesOf(authentication)).containsExactly("ROLE_" + role.name());
    }

    @Test
    void aTokenWithoutRoleHasNoAuthorities() {
        var authentication = converter.convert(jwtWith(Map.of("sub", "ana@altamar.example")));

        assertThat(rolesOf(authentication)).isEmpty();
    }

    @Test
    void aScopeClaimDoesNotGrantAnything() {
        var authentication = converter.convert(jwtWith(Map.of("sub", "x@altamar.example", "scope", "ADMIN")));

        assertThat(rolesOf(authentication)).isEmpty();
    }

    @Test
    void theNameOfTheAuthenticationIsTheSubject() {
        var authentication = converter.convert(jwtWith(Map.of("sub", "ana@altamar.example", "role", "EMPLOYEE")));

        assertThat(authentication.getName()).isEqualTo("ana@altamar.example");
    }
}
