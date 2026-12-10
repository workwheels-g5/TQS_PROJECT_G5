package pt.ua.tqs.workwheels.auth;

/** An account as shown to clients: never the password or its hash. */
public record EmployeeDto(Long id, String name, String email, String department, Role role) {

    static EmployeeDto from(Employee employee) {
        return new EmployeeDto(employee.getId(), employee.getName(), employee.getEmail(), employee.getDepartment(),
                employee.getRole());
    }
}
