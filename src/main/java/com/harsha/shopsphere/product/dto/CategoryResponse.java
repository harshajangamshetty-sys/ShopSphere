package com.harsha.shopsphere.product.dto;

import com.harsha.shopsphere.product.entity.Category;

public record CategoryResponse(Long id , String name) {

    public static CategoryResponse from(Category category) {
        return new CategoryResponse(category.getId() , category.getName());
    }
}
