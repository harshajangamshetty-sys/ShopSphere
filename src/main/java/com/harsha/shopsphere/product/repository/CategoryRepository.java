package com.harsha.shopsphere.product.repository;

import com.harsha.shopsphere.product.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CategoryRepository extends JpaRepository<Category , Long> {

    boolean existsByNameIgnoreCase(String name);
}
