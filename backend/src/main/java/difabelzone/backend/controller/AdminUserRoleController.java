package difabelzone.backend.controller;

import difabelzone.backend.dto.response.MessageResponse;
import difabelzone.backend.service.UserRoleService;
import difabelzone.backend.util.AuthUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@Tag(name = "Admin User Roles", description = "Admin-only user role management (SELLER / ADMIN / USER)")
public class AdminUserRoleController {

    private final UserRoleService userRoleService;
    private final AuthUtil authUtil;

    public AdminUserRoleController(UserRoleService userRoleService, AuthUtil authUtil) {
        this.userRoleService = userRoleService;
        this.authUtil = authUtil;
    }

    @Operation(summary = "Assign role to a user", description = "Replaces the user's roles with a single role: USER, SELLER, or ADMIN. Admin only; an admin cannot change their own role.")
    @PutMapping("/admin/users/{userId}/role")
    public ResponseEntity<MessageResponse> assignRole(@PathVariable Long userId,
                                                      @RequestBody Map<String, String> body) {
        userRoleService.assignRole(userId, body.get("role"), authUtil.loggedInUserId());
        return ResponseEntity.ok(new MessageResponse("Role updated successfully"));
    }
}
