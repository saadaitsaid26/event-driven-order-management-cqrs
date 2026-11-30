package com.enset.ordermanagement.inventory.query;

import com.enset.ordermanagement.inventory.api.CategoryListResponse;
import com.enset.ordermanagement.inventory.api.CategoryNotFoundException;
import com.enset.ordermanagement.inventory.api.CategoryResponse;
import com.enset.ordermanagement.inventory.api.ProductListResponse;
import com.enset.ordermanagement.inventory.api.ProductNotFoundException;
import com.enset.ordermanagement.inventory.api.ProductResponse;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Query-side handlers reading exclusively from the inventory MySQL projections.
 */
@Component
@Transactional(readOnly = true)
public class InventoryQueryHandler {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public InventoryQueryHandler(CategoryRepository categoryRepository, ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    @QueryHandler
    public CategoryListResponse handle(ListCategoriesQuery query) {
        return new CategoryListResponse(categoryRepository.findAllByOrderByNameAsc().stream()
                .map(CategoryResponse::from)
                .toList());
    }

    @QueryHandler
    public CategoryResponse handle(GetCategoryByIdQuery query) {
        return categoryRepository.findById(query.categoryId())
                .map(CategoryResponse::from)
                .orElseThrow(() -> new CategoryNotFoundException(query.categoryId()));
    }

    @QueryHandler
    public ProductListResponse handle(ListProductsQuery query) {
        String categoryId = normalize(query.categoryId());
        String search = normalize(query.search());
        return new ProductListResponse(productRepository.search(categoryId, query.status(), search).stream()
                .map(ProductResponse::from)
                .toList());
    }

    @QueryHandler
    public ProductResponse handle(GetProductByIdQuery query) {
        return productRepository.findById(query.productId())
                .map(ProductResponse::from)
                .orElseThrow(() -> new ProductNotFoundException(query.productId()));
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
