package com.enset.ordermanagement.inventory.api;

import com.enset.ordermanagement.inventory.domain.ProductStatus;
import com.enset.ordermanagement.inventory.query.GetProductByIdQuery;
import com.enset.ordermanagement.inventory.query.ListProductsQuery;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/inventory/products")
public class ProductQueryController {

    private final QueryGateway queryGateway;

    public ProductQueryController(QueryGateway queryGateway) {
        this.queryGateway = queryGateway;
    }

    @GetMapping
    public List<ProductResponse> list(@RequestParam(required = false) String categoryId,
                                      @RequestParam(required = false) ProductStatus status,
                                      @RequestParam(required = false) String search) {
        return queryGateway.query(
                new ListProductsQuery(categoryId, status, search),
                ResponseTypes.instanceOf(ProductListResponse.class)).join().items();
    }

    @GetMapping("/{productId}")
    public ProductResponse get(@PathVariable String productId) {
        return queryGateway.query(
                new GetProductByIdQuery(productId),
                ResponseTypes.instanceOf(ProductResponse.class)).join();
    }
}
