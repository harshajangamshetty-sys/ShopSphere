package com.harsha.shopsphere.product.repository;

import com.harsha.shopsphere.product.entity.Product;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.Locale;

public final class ProductSpecifications {

    private ProductSpecifications() {

    }

    public static Specification<Product> isActive() {
        return ((root, query, criteriaBuilder)
                -> criteriaBuilder.isTrue(root.<Boolean>get("active")));
    }

    public static Specification<Product> nameContains(String text) {
        String pattern = "%" +  text.toLowerCase(Locale.ROOT) + "%";
        return ((root, query, criteriaBuilder)
                -> criteriaBuilder.like(criteriaBuilder.lower(root.<String>get("name")) , pattern));
    }

    public static Specification<Product> inCategory(Long categoryId) {
        return (root, query, criteriaBuilder) -> criteriaBuilder.equal(root.get("category").get("id"), categoryId);
    }

    public static Specification<Product> priceAtLeast(BigDecimal min) {
        return (root, query, criteriaBuilder) -> criteriaBuilder.greaterThanOrEqualTo(root.<BigDecimal>get("price"), min);
    }

    public static Specification<Product> priceAtMost(BigDecimal max) {
        return (root, query, criteriaBuilder) -> criteriaBuilder.lessThanOrEqualTo(root.<BigDecimal>get("price"), max);
    }
}
