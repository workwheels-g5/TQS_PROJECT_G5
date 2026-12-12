package pt.ua.tqs.workwheels.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pt.ua.tqs.workwheels.common.OpenApiConfiguration;

/** Admin only (see SecurityConfiguration). Errors: 404 unknown employee, 409 own role, 422 missing or unknown role. */
@Tag(name = "Employee administration", description = "Roles of the employee accounts (admin only)")
@RestController
@RequestMapping("/api/admin/employees")
public class AdminEmployeeController {

    private final RoleService service;

    public AdminEmployeeController(RoleService service) {
        this.service = service;
    }

    /** The new role applies from the next login of that employee: tokens already issued keep the old role. */
    @SecurityRequirement(name = OpenApiConfiguration.BEARER_AUTH)
    @Operation(summary = "Change an employee's role",
            description = "Admin sets the role; it applies from that employee's next login.")
    @ApiResponse(responseCode = "200", description = "Role changed")
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token")
    @ApiResponse(responseCode = "403", description = "The caller is not an admin")
    @ApiResponse(responseCode = "404", description = "No employee with this id")
    @ApiResponse(responseCode = "409", description = "The admin tried to change their own role")
    @ApiResponse(responseCode = "422", description = "Missing or unknown role")
    @PatchMapping("/{id}/role")
    public EmployeeDto changeRole(@PathVariable Long id, @Valid @RequestBody ChangeRoleRequest request,
            Authentication admin) {
        return service.changeRole(id, request.toRole(), admin.getName());
    }
}
