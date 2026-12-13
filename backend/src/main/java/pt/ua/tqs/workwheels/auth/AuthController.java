package pt.ua.tqs.workwheels.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Errors are mapped by the common ApiExceptionHandler: 401 bad credentials, 409 duplicate email, 422 validation. */
@Tag(name = "Accounts", description = "Employee registration and login")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @Operation(summary = "Register an employee", description = "Only @altamar.example emails; the password is stored with BCrypt.")
    @ApiResponse(responseCode = "201", description = "Employee registered")
    @ApiResponse(responseCode = "409", description = "Email already registered")
    @ApiResponse(responseCode = "422", description = "Invalid name, email, password (8-72) or department")
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeDto register(@Valid @RequestBody RegisterRequest request) {
        return service.register(request);
    }

    @Operation(summary = "Log in", description = "Returns a session token (JWT, valid for 8 hours).")
    @ApiResponse(responseCode = "200", description = "Session token")
    @ApiResponse(responseCode = "401", description = "Invalid email or password")
    @ApiResponse(responseCode = "422", description = "Missing email or password")
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return service.login(request);
    }
}
