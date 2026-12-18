package com.harsha.shopsphere.product.controller;

import com.harsha.shopsphere.common.dto.PageResponse;
import com.harsha.shopsphere.common.security.AuthenticatedUser;
import com.harsha.shopsphere.product.dto.ProductRequest;
import com.harsha.shopsphere.product.dto.ProductResponse;
import com.harsha.shopsphere.product.dto.ProductStatusRequest;
import com.harsha.shopsphere.product.dto.StockUpdateRequest;
import com.harsha.shopsphere.product.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.SortDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController (ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public PageResponse<ProductResponse> search(
            @RequestParam(name = "q" , required = false) String text ,
            @RequestParam(name = "categoryId" , required = false) Long categoryId ,
            @RequestParam(name = "minPrice" , required = false) BigDecimal minPrice ,
            @RequestParam(name = "maxPrice" , required = false) BigDecimal maxPrice ,
            @SortDefault(sort = {"createdAt" , "id"} , direction = Sort.Direction.DESC) Pageable pageable
            ) {
        return productService.search(text , categoryId , minPrice , maxPrice , pageable);
    }


    @GetMapping("/{id}")
    public ProductResponse get(@PathVariable Long id) {
        return productService.getActiveById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SELLER' , 'ADMIN')")
    public ProductResponse create(@Valid @RequestBody ProductRequest request ,
                                  @AuthenticationPrincipal AuthenticatedUser caller) {
        return productService.create(request , caller.getId());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SELLER' , 'ADMIN')")
    public ProductResponse update(@PathVariable Long id ,
                                  @Valid @RequestBody ProductRequest request ,
                                  @AuthenticationPrincipal AuthenticatedUser caller) {
        return productService.update(id , request , caller.getId(), caller.isAdmin());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SELLER' , 'ADMIN')")
    public ProductResponse changeStatus(@PathVariable Long id ,
                                        @Valid @RequestBody ProductStatusRequest request ,
                                        @AuthenticationPrincipal AuthenticatedUser caller) {
        return productService.changeStatus(id , request.active() , caller.getId(), caller.isAdmin());
    }

    @PatchMapping("/{id}/stock")
    @PreAuthorize("hasAnyRole('SELLER' , 'ADMIN')")
    public ProductResponse changeStock(@PathVariable Long id ,
                                        @Valid @RequestBody StockUpdateRequest request ,
                                        @AuthenticationPrincipal AuthenticatedUser caller) {
        return productService.changeStock(id , request.stock() , caller.getId(), caller.isAdmin());
    }
}
