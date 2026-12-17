package pt.ua.tqs.workwheels.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.text.ParseException;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import pt.ua.tqs.workwheels.MutableClock;

class TokenServiceTest {

    private static final String SECRET = "unit-test-secret-with-at-least-32-bytes!";
    private static final Duration TTL = Duration.ofHours(8);

    private final MutableClock clock = new MutableClock();
    private final TokenService service = new TokenService(new JwtProperties(SECRET, TTL), clock);
    private final Employee ana = new Employee("Ana Silva", "ana@altamar.example", "$2a$04$hash", "HR");

    private JWTClaimsSet claimsOf(String token) throws ParseException {
        return SignedJWT.parse(token).getJWTClaimsSet();
    }

    @Test
    void tokenCarriesSubjectNameRoleAndIssuer() throws Exception {
        JWTClaimsSet claims = claimsOf(service.issue(ana));

        assertThat(claims.getSubject()).isEqualTo("ana@altamar.example");
        assertThat(claims.getStringClaim("name")).isEqualTo("Ana Silva");
        assertThat(claims.getStringClaim("role")).isEqualTo("EMPLOYEE");
        assertThat(claims.getIssuer()).isEqualTo("workwheels");
    }

    @Test
    void tokenExpiresAfterTheConfiguredTtl() throws Exception {
        JWTClaimsSet claims = claimsOf(service.issue(ana));

        assertThat(claims.getIssueTime().toInstant()).isEqualTo(MutableClock.DEFAULT_NOW);
        assertThat(claims.getExpirationTime().toInstant()).isEqualTo(MutableClock.DEFAULT_NOW.plus(TTL));
    }

    @Test
    void tokenIsSignedWithHs256AndVerifiesWithTheSecret() throws Exception {
        SignedJWT jwt = SignedJWT.parse(service.issue(ana));

        assertThat(jwt.getHeader().getAlgorithm()).isEqualTo(JWSAlgorithm.HS256);
        assertThat(jwt.verify(new MACVerifier(SECRET))).isTrue();
    }

    @Test
    void tokenDoesNotVerifyWithAnotherSecret() throws Exception {
        SignedJWT jwt = SignedJWT.parse(service.issue(ana));

        assertThat(jwt.verify(new MACVerifier("another-secret-with-at-least-32-bytes!!"))).isFalse();
    }

    @Test
    void secretWithFewerThan32BytesIsRejected() {
        JwtProperties shortSecret = new JwtProperties("x".repeat(31), TTL);

        assertThatThrownBy(() -> new TokenService(shortSecret, clock))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("32");
    }

    @Test
    void secretWithExactly32BytesIsAccepted() {
        assertThat(new TokenService(new JwtProperties("x".repeat(32), TTL), clock)).isNotNull();
    }

    @Test
    void propertiesNeverPrintTheSecret() {
        String printed = new JwtProperties(SECRET, TTL).toString();

        assertThat(printed).doesNotContain(SECRET).contains("PT8H");
    }

    @Test
    void missingSecretIsRejected() {
        JwtProperties noSecret = new JwtProperties(null, TTL);

        assertThatThrownBy(() -> new TokenService(noSecret, clock)).isInstanceOf(IllegalArgumentException.class);
    }
}
