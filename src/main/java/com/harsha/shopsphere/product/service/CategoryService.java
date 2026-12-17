package com.harsha.shopsphere.product.service;

import com.harsha.shopsphere.common.exception.BusinessRuleViolationException;
import com.harsha.shopsphere.common.exception.DuplicateResourceException;
import com.harsha.shopsphere.common.exception.ResourceNotFoundException;
import com.harsha.shopsphere.product.dto.CategoryRequest;
import com.harsha.shopsphere.product.dto.CategoryResponse;
import com.harsha.shopsphere.product.entity.Category;
import com.harsha.shopsphere.product.repository.CategoryRepository;
import com.harsha.shopsphere.product.repository.ProductRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoryService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public CategoryService(ProductRepository productRepository ,
                           CategoryRepository categoryRepository){
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> findAll() {
        return categoryRepository.findAll(Sort.by("name"))
                .stream()
                .map(CategoryResponse ::from)
                .toList();
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        String name = request.name().trim();
        if(categoryRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Category already exists");
        }

        return CategoryResponse.from(categoryRepository.save(new Category(name)));
    }

    @Transactional
    public CategoryResponse update(Long id , CategoryRequest request) {
        Category category = findOrThrow(id);
        String name = request.name().trim();
        if(!category.getName().equalsIgnoreCase(name) && categoryRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Category already exists");
        }
        category.setName(name);
        return CategoryResponse.from(category);
    }

    @Transactional
    public void delete(Long id) {
        Category category = findOrThrow(id);
        if(productRepository.existsByCategoryId(id)) {
            throw new BusinessRuleViolationException("Category still has products");
        }
        categoryRepository.delete(category);
    }

    private Category findOrThrow(Long id) {
       return categoryRepository.findById(id)
               .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + id));
    }
}
