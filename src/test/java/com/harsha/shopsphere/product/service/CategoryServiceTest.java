package com.harsha.shopsphere.product.service;

import com.harsha.shopsphere.common.exception.BusinessRuleViolationException;
import com.harsha.shopsphere.common.exception.DuplicateResourceException;
import com.harsha.shopsphere.product.dto.CategoryRequest;
import com.harsha.shopsphere.product.dto.CategoryResponse;
import com.harsha.shopsphere.product.entity.Category;
import com.harsha.shopsphere.product.repository.CategoryRepository;
import com.harsha.shopsphere.product.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    void create_trimsTheName() {
        when(categoryRepository.existsByNameIgnoreCase("Books")).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CategoryResponse response = categoryService.create(new CategoryRequest("  Books "));

        assertEquals("Books", response.name());
    }

    @Test
    void create_duplicateName_isRejected_andNothingIsSaved() {
        when(categoryRepository.existsByNameIgnoreCase("Books")).thenReturn(true);

        assertThrows(DuplicateResourceException.class,
                () -> categoryService.create(new CategoryRequest("Books")));

        verify(categoryRepository, never()).save(any(Category.class));
    }

    @Test
    void delete_categoryWithProducts_isRejected() {
        Category category = new Category("Books");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(productRepository.existsByCategoryId(1L)).thenReturn(true);

        assertThrows(BusinessRuleViolationException.class, () -> categoryService.delete(1L));

        verify(categoryRepository, never()).delete(any(Category.class));
    }

    @Test
    void delete_emptyCategory_isDeleted() {
        Category category = new Category("Books");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(productRepository.existsByCategoryId(1L)).thenReturn(false);

        categoryService.delete(1L);

        verify(categoryRepository).delete(category);
    }
}