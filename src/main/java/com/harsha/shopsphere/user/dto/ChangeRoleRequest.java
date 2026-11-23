package com.harsha.shopsphere.user.dto;

import com.harsha.shopsphere.user.Role;
import jakarta.validation.constraints.NotNull;

public record ChangeRoleRequest(
        @NotNull
        Role role
) {
}
