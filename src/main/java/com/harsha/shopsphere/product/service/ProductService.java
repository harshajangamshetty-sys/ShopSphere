package com.harsha.shopsphere.product.service;


import com.harsha.shopsphere.common.dto.PageResponse;
import com.harsha.shopsphere.common.exception.BadRequestException;
import com.harsha.shopsphere.common.exception.ResourceNotFoundException;
import com.harsha.shopsphere.product.dto.ProductRequest;
import com.harsha.shopsphere.product.dto.ProductResponse;
import com.harsha.shopsphere.product.entity.Category;
import com.harsha.shopsphere.product.entity.Product;
import com.harsha.shopsphere.product.repository.CategoryRepository;
import com.harsha.shopsphere.product.repository.ProductRepository;
import com.harsha.shopsphere.product.repository.ProductSpecifications;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Set;

@Service
public class ProductService {

    private final static Set<String> SORTABLE_FIELDS = Set.of("id" , "name" , "price" , "stock" , "createdAt");

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public ProductService(ProductRepository productRepository ,
    CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    //public reads
    @Cacheable(
            value = "productPages",
            key = "T(java.lang.String).valueOf(#text == null ? '' : #text.trim().toLowerCase())"
                    + " + '|' + #categoryId"
                    + " + '|' + #minPrice"
                    + " + '|' + #maxPrice"
                    + " + '|' + #pageable.pageNumber"
                    + " + '|' + #pageable.pageSize"
                    + " + '|' + #pageable.sort"
    )
    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> search(String text , Long categoryId ,
                                                BigDecimal minPrice , BigDecimal maxPrice ,
                                                Pageable pageable) {
        requireSortable(pageable);
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BadRequestException("minPrice cannot be greater than maxPrice");
        }

        Specification<Product> spec = ProductSpecifications.isActive();

        if(text != null && !text.isBlank()) {
            spec = spec.and(ProductSpecifications.nameContains(text.trim()));
        }
        if(categoryId != null) {
            spec = spec.and(ProductSpecifications.inCategory(categoryId));
        }
        if(minPrice != null) {
            spec = spec.and(ProductSpecifications.priceAtLeast(minPrice));
        }
        if(maxPrice != null) {
            spec = spec.and(ProductSpecifications.priceAtMost(maxPrice));
        }
        Pageable stablePageable = withIdTieBreaker(pageable);
        return PageResponse.from(productRepository.findAll(spec , stablePageable) , ProductResponse::from);
    }

    @Cacheable(value = "product" , key = "#id")
    @Transactional(readOnly = true)
    public ProductResponse getActiveById(Long id) {
            Product product = findOrThrow(id);
            if(!product.isActive()) {
                throw new ResourceNotFoundException("Product not found: " + id);
            }
                return ProductResponse.from(product);
    }

    //seller
    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> getBySellerId(Long sellerId , Pageable pageable) {
        requireSortable(pageable);

        return PageResponse.from(productRepository.findBySellerId(sellerId , withIdTieBreaker(pageable)) , ProductResponse ::from);
    }

    @CacheEvict(value = "productPages", allEntries = true)
    @Transactional
    public ProductResponse create(ProductRequest request , Long sellerId) {
        Category category = findCategory(request.categoryId());
        Product product = new Product(sellerId , category ,
                request.name().trim() , clean(request.description()) ,
                request.price() , request.stock());

        return ProductResponse.from(productRepository.save(product));
    }

    @Caching(evict = {
            @CacheEvict(value = "product", key = "#id"),
            @CacheEvict(value = "productPages", allEntries = true)
    })
    @Transactional
    public ProductResponse update(Long id , ProductRequest request , Long actingUserId , boolean admin) {
        Product product = findOrThrow(id);
        requireOwnerOrAdmin(product , actingUserId , admin);

        product.setCategory(findCategory(request.categoryId()));
        product.setName(request.name().trim());
        product.setPrice(request.price());
        product.setDescription(clean(request.description()));
        product.setStock(request.stock());

        return ProductResponse.from(product);
    }

    @Caching(evict = {
            @CacheEvict(value = "product", key = "#id"),
            @CacheEvict(value = "productPages", allEntries = true)
    })
    @Transactional
    public ProductResponse changeStatus(Long id , boolean active , Long actingUserId , boolean admin) {
        Product product = findOrThrow(id);
        requireOwnerOrAdmin(product , actingUserId , admin);
        product.setActive(active);
        return ProductResponse.from(product);
    }

    @Caching(evict = {
            @CacheEvict(value = "product", key = "#id"),
            @CacheEvict(value = "productPages", allEntries = true)
    })
    @Transactional
    public ProductResponse changeStock(Long id , int stock , Long actingUserId , boolean admin) {
        Product product = findOrThrow(id);
        requireOwnerOrAdmin(product , actingUserId , admin);
        product.setStock(stock);
        return ProductResponse.from(product);
    }

    //helpers
    private void requireOwnerOrAdmin (Product product , Long actingUserId , boolean admin) {
        if(!admin && !product.getSellerId().equals(actingUserId)) {
            throw new AccessDeniedException("You can only modify your own products");
        }
    }

    private void requireSortable(Pageable pageable) {
        pageable.getSort().forEach(order -> {
            if(!SORTABLE_FIELDS.contains(order.getProperty())) {
                throw new BadRequestException("Unsupported sort field");
            }
        });
    }

    private Pageable withIdTieBreaker(Pageable pageable) {
        if(pageable.isUnpaged()) {
            return pageable;
        }
        Sort sort = pageable.getSort();
        if(sort.getOrderFor("id") != null) {
            return pageable;
        }
        Sort.Direction direction = Sort.Direction.ASC;
        for(Sort.Order order : sort) {
            direction = order.getDirection();
        }
        return PageRequest.of(pageable.getPageNumber() , pageable.getPageSize() ,
                sort.and(Sort.by(direction , "id")));
    }

    private Product findOrThrow (Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
    }

    private Category findCategory (Long id) {
        return categoryRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Category not found: " + id));
    }

    private String clean(String text) {
        return (text == null || text.isBlank()) ? null : text.trim();
    }
}
