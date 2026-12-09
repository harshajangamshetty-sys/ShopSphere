package com.harsha.shopsphere.user.controller;

import com.harsha.shopsphere.common.dto.PageResponse;
import com.harsha.shopsphere.user.dto.ChangeRoleRequest;
import com.harsha.shopsphere.user.dto.ChangeStatusRequest;
import com.harsha.shopsphere.user.dto.UpdateProfileRequest;
import com.harsha.shopsphere.user.dto.UserResponse;
import com.harsha.shopsphere.user.security.CustomUserDetails;
import com.harsha.shopsphere.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.SortDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // ---------- any logged-in user ----------
    // @AuthenticationPrincipal gives the CustomUserDetails our converter put in the SecurityContext.

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public UserResponse me(@AuthenticationPrincipal CustomUserDetails principal) {
        return userService.getById(principal.getId());
    }

    @PutMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public UserResponse updateMe(@AuthenticationPrincipal CustomUserDetails principal,
                                 @Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(principal.getId(), request);
    }

    // ---------- admin only: URL rule in SecurityConfig AND @PreAuthorize (two layers) ----------

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<UserResponse> getAll(
            @SortDefault(sort = {"createdAt", "id"}, direction = Sort.Direction.DESC) Pageable pageable) {
        return userService.getAll(pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse getById(@PathVariable Long id) {
        return userService.getById(id);
    }

    @PatchMapping("/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse changeRole(@PathVariable Long id,
                                   @Valid @RequestBody ChangeRoleRequest request,
                                   @AuthenticationPrincipal CustomUserDetails admin) {
        return userService.changeRole(id, request.role(), admin.getId());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse changeStatus(@PathVariable Long id,
                                     @Valid @RequestBody ChangeStatusRequest request,
                                     @AuthenticationPrincipal CustomUserDetails admin) {
        return userService.changeStatus(id, request.active(), admin.getId());
    }
}