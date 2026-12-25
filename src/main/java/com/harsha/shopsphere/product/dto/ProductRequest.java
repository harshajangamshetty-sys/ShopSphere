package com.harsha.shopsphere.product.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record ProductRequest(

        @NotBlank(message = "Name is Required")
        @Size(max = 200 , message = "Name must be at most 200 characters")
        String name ,

        @Size(max = 2000 , message = "Name must be at most 2000 characters")
        String description ,

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.01" , message = "Price must be at least 0.01")
        @Digits(integer = 10 , fraction = 2 , message = "Price allows at most 2 decimal places")
        BigDecimal price ,

        @NotNull(message = "Stock is required")
        @Min(value = 0 , message = "Stock cannot be negative")
        Integer stock ,

        @NotNull(message = "Category is required")
        Long categoryId
) {
}
