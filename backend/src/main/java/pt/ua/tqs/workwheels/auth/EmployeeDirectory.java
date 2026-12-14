package pt.ua.tqs.workwheels.auth;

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
}
