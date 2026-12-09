package pt.ua.tqs.workwheels;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.context.annotation.Import;
import pt.ua.tqs.workwheels.auth.SecurityConfiguration;

/** For @WebMvcTest classes: adds the real security rules (not part of the slice) and the test clock they need. */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Import({SecurityConfiguration.class, TestClockConfiguration.class})
public @interface WebSecurityTest {
}
