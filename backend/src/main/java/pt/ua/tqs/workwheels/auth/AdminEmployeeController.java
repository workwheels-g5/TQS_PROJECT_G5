package pt.ua.tqs.workwheels.auth;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Admin only (see SecurityConfiguration). Errors: 404 unknown employee, 409 own role, 422 missing or unknown role. */
@RestController
@RequestMapping("/api/admin/employees")
public class AdminEmployeeController {

    private final RoleService service;

    public AdminEmployeeController(RoleService service) {
        this.service = service;
    }

    /** The new role applies from the next login of that employee: tokens already issued keep the old role. */
    @PatchMapping("/{id}/role")
    public EmployeeDto changeRole(@PathVariable Long id, @Valid @RequestBody ChangeRoleRequest request,
            Authentication admin) {
        return service.changeRole(id, request.toRole(), admin.getName());
    }
}
