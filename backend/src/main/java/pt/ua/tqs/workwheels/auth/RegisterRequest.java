package pt.ua.tqs.workwheels.auth;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;

/** Body of POST /api/auth/register. Invalid values are answered with 422. */
public record RegisterRequest(
        @NotBlank @Size(max = RegisterRequest.MAX_NAME_LENGTH) String name,
        @NotBlank @Email @Size(max = RegisterRequest.MAX_EMAIL_LENGTH)
        @Pattern(regexp = ".+@altamar\\.example", flags = Pattern.Flag.CASE_INSENSITIVE,
                message = "only @altamar.example emails are accepted") String email,
        @NotBlank @Size(min = RegisterRequest.MIN_PASSWORD_LENGTH, max = RegisterRequest.MAX_PASSWORD_LENGTH)
        String password,
        @NotBlank @Size(max = RegisterRequest.MAX_DEPARTMENT_LENGTH) String department) {

    static final int MAX_NAME_LENGTH = 255;
    static final int MAX_EMAIL_LENGTH = 255;
    static final int MIN_PASSWORD_LENGTH = 8;
    /** BCrypt only uses the first 72 bytes of a password. */
    static final int MAX_PASSWORD_LENGTH = 72;
    static final int MAX_DEPARTMENT_LENGTH = 100;

    /** Characters can take several bytes, and BCrypt refuses more than 72 bytes (too many characters: see @Size). */
    @AssertTrue(message = "password must have at most 72 bytes")
    boolean isPasswordWithinBcryptLimit() {
        return password == null || password.length() > MAX_PASSWORD_LENGTH
                || password.getBytes(StandardCharsets.UTF_8).length <= MAX_PASSWORD_LENGTH;
    }
}
