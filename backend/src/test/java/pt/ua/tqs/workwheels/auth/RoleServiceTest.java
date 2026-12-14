package pt.ua.tqs.workwheels.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.NotFoundException;

@ExtendWith(MockitoExtension.class)
class RoleServiceTest {

    private static final String ADMIN_EMAIL = "admin@altamar.example";

    @Mock
    private EmployeeRepository repository;

    private RoleService service;
    private final Employee ana = new Employee("Ana Silva", "ana@altamar.example", "$2a$04$hash", "HR");

    @BeforeEach
    void setUp() {
        service = new RoleService(repository);
    }

    @Test
    void anEmployeeBecomesAnOperator() {
        when(repository.findById(7L)).thenReturn(Optional.of(ana));

        EmployeeDto changed = service.changeRole(7L, Role.OPERATOR, ADMIN_EMAIL);

        assertThat(changed.role()).isEqualTo(Role.OPERATOR);
        assertThat(ana.getRole()).isEqualTo(Role.OPERATOR);
        assertThat(changed.email()).isEqualTo("ana@altamar.example");
    }

    @Test
    void anOperatorCanBeDemotedBackToEmployee() {
        ana.changeRole(Role.OPERATOR);
        when(repository.findById(7L)).thenReturn(Optional.of(ana));

        assertThat(service.changeRole(7L, Role.EMPLOYEE, ADMIN_EMAIL).role()).isEqualTo(Role.EMPLOYEE);
    }

    @Test
    void unknownEmployeeIsNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.changeRole(99L, Role.OPERATOR, ADMIN_EMAIL))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("employee 99 not found");
    }

    @Test
    void anAdminCannotChangeTheirOwnRole() {
        Employee admin = new Employee("Admin", ADMIN_EMAIL, "$2a$04$hash", "IT");
        admin.changeRole(Role.ADMIN);
        when(repository.findById(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> service.changeRole(1L, Role.EMPLOYEE, ADMIN_EMAIL))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("an admin cannot change their own role");
        assertThat(admin.getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    void theOwnAccountIsRecognisedWhateverTheCaseOfTheTokenSubject() {
        Employee admin = new Employee("Admin", ADMIN_EMAIL, "$2a$04$hash", "IT");
        when(repository.findById(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> service.changeRole(1L, Role.EMPLOYEE, "Admin@Altamar.Example"))
                .isInstanceOf(BusinessRuleException.class);
    }
}
