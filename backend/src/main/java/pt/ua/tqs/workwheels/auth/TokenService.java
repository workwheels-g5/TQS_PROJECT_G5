package pt.ua.tqs.workwheels.auth;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import org.springframework.stereotype.Service;

/** Issues the session tokens: JWT signed with HS256. Checking them on requests is SCRUM-25. */
@Service
public class TokenService {

    static final String ISSUER = "workwheels";
    static final int MIN_SECRET_BYTES = 32;

    private final MACSigner signer;
    private final JwtProperties properties;
    private final Clock clock;

    public TokenService(JwtProperties properties, Clock clock) {
        String configured = properties.secret();
        byte[] secret = configured == null ? new byte[0] : configured.getBytes(StandardCharsets.UTF_8);
        if (secret.length < MIN_SECRET_BYTES) {
            throw new IllegalArgumentException(
                    "workwheels.jwt.secret must have at least " + MIN_SECRET_BYTES + " bytes");
        }
        try {
            this.signer = new MACSigner(secret);
        } catch (JOSEException e) {
            throw new IllegalArgumentException("workwheels.jwt.secret cannot be used as an HS256 key", e);
        }
        this.properties = properties;
        this.clock = clock;
    }

    public String issue(Employee employee) {
        Instant now = clock.instant();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(employee.getEmail())
                .claim("name", employee.getName())
                .claim("role", employee.getRole().name())
                .issuer(ISSUER)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plus(properties.ttl())))
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        try {
            jwt.sign(signer);
        } catch (JOSEException e) {
            throw new IllegalStateException("could not sign the session token", e);
        }
        return jwt.serialize();
    }
}
