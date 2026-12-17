package pt.ua.tqs.workwheels.auth;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** What the other features need to know about an employee, without seeing the account itself. */
@Service
public class EmployeeDirectory {

    private final EmployeeRepository employees;

    public EmployeeDirectory(EmployeeRepository employees) {
        this.employees = employees;
    }

    /**
     * The department of the employee, or empty when there is no account with this (lower case) email. The account
     * row stays locked until the caller's transaction ends, so two requests of the same employee run one after
     * the other and cannot both pass the "one reservation or trip" rule (R8).
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<String> lockAndGetDepartment(String email) {
        return employees.findWithLockByEmail(email).map(Employee::getDepartment);
    }

    /** A technician who repairs scooters: an account with the OPERATOR role (SCRUM-36). */
    public record Technician(String name, String email) {
    }

    /** The technicians maintenance tickets can be assigned to, by name. */
    @Transactional(readOnly = true)
    public List<Technician> technicians() {
        return employees.findByRoleOrderByNameAscEmailAsc(Role.OPERATOR).stream()
                .map(employee -> new Technician(employee.getName(), employee.getEmail()))
                .toList();
    }

    /** The technician with this email (in any case), or empty when there is no such OPERATOR account. */
    @Transactional(readOnly = true)
    public Optional<Technician> technician(String email) {
        return employees.findByEmail(email.toLowerCase(Locale.ROOT))
                .filter(employee -> employee.getRole() == Role.OPERATOR)
                .map(employee -> new Technician(employee.getName(), employee.getEmail()));
    }
}
