package pt.ua.tqs.workwheels.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.InvalidCredentialsException;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String PASSWORD = "s3cret-pass";

    @Mock
    private EmployeeRepository repository;

    @Mock
    private TokenService tokens;

    private PasswordEncoder encoder;
    private AuthService service;

    @BeforeEach
    void setUp() {
        // Low cost keeps the tests fast; the algorithm is the production one.
        encoder = spy(new BCryptPasswordEncoder(4));
        service = new AuthService(repository, encoder, tokens);
    }

    private Employee savedEmployee() {
        ArgumentCaptor<Employee> captor = ArgumentCaptor.forClass(Employee.class);
        verify(repository).saveAndFlush(captor.capture());
        return captor.getValue();
    }

    @Test
    void registerCreatesAnEmployeeWithTheEmployeeRole() {
        when(repository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));

        EmployeeDto dto = service.register(new RegisterRequest("Ana Silva", "ana@altamar.example", PASSWORD, "HR"));

        assertThat(dto.role()).isEqualTo(Role.EMPLOYEE);
        assertThat(dto.name()).isEqualTo("Ana Silva");
        assertThat(dto.email()).isEqualTo("ana@altamar.example");
        assertThat(dto.department()).isEqualTo("HR");
    }

    @Test
    void registerStoresABcryptHashNeverThePlainPassword() {
        when(repository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));

        service.register(new RegisterRequest("Ana Silva", "ana@altamar.example", PASSWORD, "HR"));

        String hash = savedEmployee().getPasswordHash();
        assertThat(hash).isNotEqualTo(PASSWORD).startsWith("$2");
        assertThat(encoder.matches(PASSWORD, hash)).isTrue();
    }

    @Test
    void registerTrimsAndLowerCasesTheEmail() {
        when(repository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));

        EmployeeDto dto = service.register(new RegisterRequest("Ana", "  Ana.Silva@ALTAMAR.example ", PASSWORD, "HR"));

        assertThat(dto.email()).isEqualTo("ana.silva@altamar.example");
        verify(repository).existsByEmail("ana.silva@altamar.example");
        assertThat(savedEmployee().getEmail()).isEqualTo("ana.silva@altamar.example");
    }

    @Test
    void registerRejectsAnEmailAlreadyRegistered() {
        when(repository.existsByEmail("ana@altamar.example")).thenReturn(true);

        assertThatThrownBy(() -> service.register(new RegisterRequest("Ana", "ana@altamar.example", PASSWORD, "HR")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("email already registered");
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void registerRejectsTheSameEmailInAnotherCase() {
        when(repository.existsByEmail("ana@altamar.example")).thenReturn(true);

        assertThatThrownBy(() -> service.register(new RegisterRequest("Ana", "Ana@Altamar.Example", PASSWORD, "HR")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("email already registered");
    }

    @Test
    void loginWithTheRightPasswordReturnsAToken() {
        Employee ana = new Employee("Ana", "ana@altamar.example", encoder.encode(PASSWORD), "HR");
        when(repository.findByEmail("ana@altamar.example")).thenReturn(Optional.of(ana));
        when(tokens.issue(ana)).thenReturn("the.jwt.token");

        LoginResponse response = service.login(new LoginRequest("Ana@altamar.example", PASSWORD));

        assertThat(response.token()).isEqualTo("the.jwt.token");
    }

    @Test
    void loginWithAWrongPasswordIsRefusedWithoutToken() {
        Employee ana = new Employee("Ana", "ana@altamar.example", encoder.encode(PASSWORD), "HR");
        when(repository.findByEmail("ana@altamar.example")).thenReturn(Optional.of(ana));

        assertThatThrownBy(() -> service.login(new LoginRequest("ana@altamar.example", "wrong-password")))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("invalid email or password");
        verify(tokens, never()).issue(any());
    }

    @Test
    void loginWithAnUnknownEmailGivesTheSameErrorAndStillChecksAPassword() {
        when(repository.findByEmail("nobody@altamar.example")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest("nobody@altamar.example", PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("invalid email or password");
        verify(encoder).matches(anyString(), anyString());
        verify(tokens, never()).issue(any());
    }

    @Test
    void loginWithAPasswordLongerThanBcryptAcceptsIsRefusedLikeAnyWrongPassword() {
        Employee ana = new Employee("Ana", "ana@altamar.example", encoder.encode(PASSWORD), "HR");
        when(repository.findByEmail("ana@altamar.example")).thenReturn(Optional.of(ana));

        assertThatThrownBy(() -> service.login(new LoginRequest("ana@altamar.example", "x".repeat(73))))
                .isInstanceOf(InvalidCredentialsException.class);
    }
}
