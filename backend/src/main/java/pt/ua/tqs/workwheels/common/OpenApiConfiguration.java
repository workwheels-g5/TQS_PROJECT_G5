package pt.ua.tqs.workwheels.common;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Title and description of the OpenAPI document served at /api/docs (Swagger UI at /api/docs/ui). */
@Configuration
public class OpenApiConfiguration {

    /** Name the protected operations refer to in {@code @SecurityRequirement}. */
    public static final String BEARER_AUTH = "bearerAuth";

    @Bean
    OpenAPI workWheelsApi() {
        SecurityScheme bearer = new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .description("Token returned by POST /api/auth/login");
        return new OpenAPI().components(new Components().addSecuritySchemes(BEARER_AUTH, bearer)).info(new Info()
                .title("WorkWheels API")
                .version("v1")
                .description("""
                        Corporate e-scooter fleet of Altamar Industrial: hubs, scooters, trips and employee accounts.
                        Errors use the problem-detail format (RFC 9457): 401 bad credentials, 404 not found,
                        409 business rule broken or duplicate, 422 invalid input. Business rules R1-R13 are in the
                        Product Specification."""));
    }
}
