package pt.ua.tqs.workwheels.acceptance;

import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import pt.ua.tqs.workwheels.TestClockConfiguration;
import pt.ua.tqs.workwheels.TestcontainersConfiguration;

/** One Spring context (and one PostgreSQL container) shared by all scenarios, with a clock the steps can set. */
@CucumberContextConfiguration
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, TestClockConfiguration.class})
public class CucumberSpringConfiguration {
}
