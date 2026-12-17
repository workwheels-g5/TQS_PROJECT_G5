package pt.ua.tqs.workwheels.acceptance;

import io.cucumber.spring.ScenarioScope;
import org.springframework.stereotype.Component;
import org.springframework.test.web.servlet.MvcResult;

/** What one step leaves for the next ones, reset for every scenario. */
@Component
@ScenarioScope
public class ScenarioState {

    Long hubId;
    MvcResult lastResponse;
    String rejectionReason;
    /** Session token of the user the scenario logged in as; null means an operator is used behind the scenes. */
    String token;
}
