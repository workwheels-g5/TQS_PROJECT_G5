package pt.ua.tqs.workwheels.auth;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.InvalidCredentialsException;

@Service
public class AuthService {

    private final EmployeeRepository employees;
    private final PasswordEncoder encoder;
    private final TokenService tokens;
    /** Checked when the email is unknown, so the response time does not tell whether an account exists. */
    private final String dummyHash;

    public AuthService(EmployeeRepository employees, PasswordEncoder encoder, TokenService tokens) {
        this.employees = employees;
        this.encoder = encoder;
        this.tokens = tokens;
        this.dummyHash = encoder.encode(UUID.randomUUID().toString());
    }

    /** Creates an EMPLOYEE account. The email is the identity: one account per address, whatever the case. */
    @Transactional
    public EmployeeDto register(RegisterRequest request) {
        String email = normalize(request.email());
        if (employees.existsByEmail(email)) {
            throw new BusinessRuleException("email already registered");
        }
        // Flushed here so that a race on the unique index fails inside this call (409), not at commit.
        Employee saved = employees.saveAndFlush(new Employee(request.name().trim(), email,
                encoder.encode(request.password()), request.department().trim()));
        return EmployeeDto.from(saved);
    }

    /** Wrong password and unknown email give the same error and both run a BCrypt check. */
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        Employee employee = employees.findByEmail(normalize(request.email())).orElse(null);
        String hash = employee == null ? dummyHash : employee.getPasswordHash();
        boolean passwordMatches = fitsBcrypt(request.password()) && encoder.matches(request.password(), hash);
        if (employee == null || !passwordMatches) {
            throw new InvalidCredentialsException();
        }
        return new LoginResponse(tokens.issue(employee));
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /** BCrypt refuses passwords over 72 bytes; none of those can be a registered password. */
    private static boolean fitsBcrypt(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length <= RegisterRequest.MAX_PASSWORD_LENGTH;
    }
}
