package pt.ua.tqs.workwheels.auth;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Signing secret (at least 32 bytes, from the environment) and lifetime of the session tokens. */
@ConfigurationProperties("workwheels.jwt")
public record JwtProperties(String secret, Duration ttl) {

    /** The generated toString would print the secret in logs and error messages. */
    @Override
    public String toString() {
        return "JwtProperties[secret=****, ttl=" + ttl + "]";
    }
}
