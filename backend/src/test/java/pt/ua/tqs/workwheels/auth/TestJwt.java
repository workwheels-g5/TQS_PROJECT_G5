package pt.ua.tqs.workwheels.auth;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Date;

/** Builds tokens that TokenService would never issue (other issuer, role that does not exist). */
final class TestJwt {

    private TestJwt() {
    }

    static String signed(JwtProperties properties, Clock clock, String issuer, String role) throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("someone@altamar.example")
                .claim("role", role)
                .issuer(issuer)
                .expirationTime(Date.from(clock.instant().plus(properties.ttl())))
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        jwt.sign(new MACSigner(properties.secret().getBytes(StandardCharsets.UTF_8)));
        return jwt.serialize();
    }
}
