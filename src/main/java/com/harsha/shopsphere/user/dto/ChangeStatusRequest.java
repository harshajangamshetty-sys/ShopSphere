package com.harsha.shopsphere.user.dto;

import jakarta.validation.constraints.NotNull;

public record ChangeStatusRequest (
        @NotNull
        Boolean active
) {
}
