package pt.ua.tqs.workwheels;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** An already authenticated caller for tests that are not about access control. */
public final class AccessTestSupport {

    private AccessTestSupport() {
    }

    public static RequestPostProcessor operator() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_OPERATOR"));
    }
}
