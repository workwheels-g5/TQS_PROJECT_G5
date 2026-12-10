package pt.ua.tqs.workwheels.auth;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Boundary values of the registration rules, checked on the bean validation annotations alone. */
class RegisterRequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        factory.close();
    }

    private static Set<String> invalidFields(String name, String email, String password, String department) {
        return validator.validate(new RegisterRequest(name, email, password, department)).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }

    private static Set<String> invalidFieldsForPassword(String password) {
        return invalidFields("Ana", "ana@altamar.example", password, "HR");
    }

    @Test
    void aCompleteRequestIsValid() {
        assertThat(invalidFields("Ana Silva", "ana@altamar.example", "12345678", "HR")).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {7, 73})
    void passwordOutsideTheBoundsIsInvalid(int length) {
        assertThat(invalidFieldsForPassword("p".repeat(length))).containsExactly("password");
    }

    @ParameterizedTest
    @ValueSource(ints = {8, 72})
    void passwordOnTheBoundsIsValid(int length) {
        assertThat(invalidFieldsForPassword("p".repeat(length))).isEmpty();
    }

    @Test
    void passwordOf72BytesIsValidAndOf73BytesIsNotEvenWithFewCharacters() {
        // "é" takes 2 bytes in UTF-8, and BCrypt only reads 72 bytes.
        assertThat(invalidFieldsForPassword("é".repeat(36))).isEmpty();
        assertThat(invalidFieldsForPassword("é".repeat(36) + "x")).containsExactly("passwordWithinBcryptLimit");
    }

    @Test
    void name255CharactersIsValidAnd256IsNot() {
        assertThat(invalidFields("n".repeat(255), "ana@altamar.example", "12345678", "HR")).isEmpty();
        assertThat(invalidFields("n".repeat(256), "ana@altamar.example", "12345678", "HR")).containsExactly("name");
    }

    @Test
    void department100CharactersIsValidAnd101IsNot() {
        assertThat(invalidFields("Ana", "ana@altamar.example", "12345678", "d".repeat(100))).isEmpty();
        assertThat(invalidFields("Ana", "ana@altamar.example", "12345678", "d".repeat(101)))
                .containsExactly("department");
    }

    @Test
    void blankFieldsAreInvalid() {
        assertThat(invalidFields(" ", "", "        ", "")).containsExactlyInAnyOrder("name", "email", "password",
                "department");
    }

    @Test
    void nullFieldsAreInvalid() {
        assertThat(invalidFields(null, null, null, null)).containsExactlyInAnyOrder("name", "email", "password",
                "department");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ana@altamar.example", "ANA@ALTAMAR.EXAMPLE", "ana@Altamar.Example"})
    void altamarDomainIsAcceptedInAnyCase(String email) {
        assertThat(invalidFields("Ana", email, "12345678", "HR")).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ana@altamar.example.com", "ana@gmail.com", "ana@xaltamar.example",
            "ana@altamar.examples", "ana@sub.altamar.example", "ana"})
    void anyOtherDomainIsRejectedWithAClearMessage(String email) {
        var violations = validator.validate(new RegisterRequest("Ana", email, "12345678", "HR"));

        assertThat(violations).extracting(violation -> violation.getPropertyPath().toString())
                .contains("email");
        if (email.contains("@")) {
            assertThat(violations).extracting(violation -> violation.getMessage())
                    .contains("only @altamar.example emails are accepted");
        }
    }
}
