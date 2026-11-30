package com.enset.ordermanagement.inventory.api;

import com.enset.ordermanagement.inventory.query.GetCategoryByIdQuery;
import com.enset.ordermanagement.inventory.query.ListCategoriesQuery;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/inventory/categories")
public class CategoryQueryController {

    private final QueryGateway queryGateway;

    public CategoryQueryController(QueryGateway queryGateway) {
        this.queryGateway = queryGateway;
    }

    @GetMapping
    public List<CategoryResponse> list() {
        return queryGateway.query(
                new ListCategoriesQuery(),
                ResponseTypes.instanceOf(CategoryListResponse.class)).join().items();
    }

    @GetMapping("/{categoryId}")
    public CategoryResponse get(@PathVariable String categoryId) {
        return queryGateway.query(
                new GetCategoryByIdQuery(categoryId),
                ResponseTypes.instanceOf(CategoryResponse.class)).join();
    }
}
