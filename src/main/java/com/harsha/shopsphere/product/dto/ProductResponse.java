package com.harsha.shopsphere.product.dto;

import com.harsha.shopsphere.product.entity.Product;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(

        Long id ,
        String name ,
        String description ,
        BigDecimal price ,
        int stock ,
        boolean active ,
        Long sellerId ,
        Long categoryId ,
        String categoryName ,
        Instant createdAt
) {

    public static ProductResponse from(Product product) {
        return new ProductResponse(
                product.getId() ,
                product.getName() ,
                product.getDescription() ,
                product.getPrice() ,
                product.getStock() ,
                product.isActive() ,
                product.getSellerId() ,
                product.getCategory().getId() ,
                product.getCategory().getName() ,
                product.getCreatedAt()
        );
    }
}
