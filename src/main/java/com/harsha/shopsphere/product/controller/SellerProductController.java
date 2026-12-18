package com.harsha.shopsphere.product.controller;

import com.harsha.shopsphere.common.dto.PageResponse;
import com.harsha.shopsphere.common.security.AuthenticatedUser;
import com.harsha.shopsphere.product.dto.ProductResponse;
import com.harsha.shopsphere.product.service.ProductService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.SortDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sellers/me/products")
public class SellerProductController {

    private final ProductService productService;

    public SellerProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    @PreAuthorize("hasRole('SELLER')")
    public PageResponse<ProductResponse> myProducts(
            @AuthenticationPrincipal AuthenticatedUser seller ,
            @SortDefault(sort = {"createdAt" , "id"} , direction = Sort.Direction.DESC)Pageable pageable) {
        return productService.getBySellerId(seller.getId() , pageable);
    }
}
