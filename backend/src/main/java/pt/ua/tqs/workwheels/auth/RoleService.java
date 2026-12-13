package pt.ua.tqs.workwheels.auth;

import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.NotFoundException;

@Service
public class RoleService {

    private final EmployeeRepository employees;

    public RoleService(EmployeeRepository employees) {
        this.employees = employees;
    }

    /**
     * Gives the employee a new role. The role is written in the session token when the employee logs in, so the
     * change applies from their next login: a token issued before keeps the old role until it expires.
     * An admin cannot change their own role (that could leave the system without an admin).
     *
     * @param actingEmail the subject of the admin's token
     */
    @Transactional
    public EmployeeDto changeRole(Long employeeId, Role newRole, String actingEmail) {
        Employee employee = employees.findById(employeeId)
                .orElseThrow(() -> new NotFoundException("employee " + employeeId + " not found"));
        if (employee.getEmail().equals(actingEmail.trim().toLowerCase(Locale.ROOT))) {
            throw new BusinessRuleException("an admin cannot change their own role");
        }
        employee.changeRole(newRole);
        return EmployeeDto.from(employee);
    }
}
