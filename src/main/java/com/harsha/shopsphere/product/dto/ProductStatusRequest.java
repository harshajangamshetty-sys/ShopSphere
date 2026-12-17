package com.harsha.shopsphere.product.dto;

import jakarta.validation.constraints.NotNull;

public record ProductStatusRequest(

        @NotNull(message = "Active flag is required")
        Boolean active
) {
}
