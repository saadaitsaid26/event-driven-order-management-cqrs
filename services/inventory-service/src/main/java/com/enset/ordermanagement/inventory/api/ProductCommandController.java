package com.enset.ordermanagement.inventory.api;

import com.enset.ordermanagement.inventory.command.AdjustStockCommand;
import com.enset.ordermanagement.inventory.command.ChangeProductStatusCommand;
import com.enset.ordermanagement.inventory.command.CreateProductCommand;
import com.enset.ordermanagement.inventory.command.UpdateProductCommand;
import com.enset.ordermanagement.inventory.query.GetCategoryByIdQuery;
import jakarta.validation.Valid;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/inventory/products")
public class ProductCommandController {

    private final CommandGateway commandGateway;
    private final QueryGateway queryGateway;

    public ProductCommandController(CommandGateway commandGateway, QueryGateway queryGateway) {
        this.commandGateway = commandGateway;
        this.queryGateway = queryGateway;
    }

    @PostMapping
    public ResponseEntity<InventoryCommandResponse> create(@Valid @RequestBody CreateProductRequest request) {
        verifyCategoryExists(request.categoryId());
        String productId = UUID.randomUUID().toString();
        commandGateway.sendAndWait(new CreateProductCommand(
                UUID.randomUUID(),
                Instant.now(),
                productId,
                request.categoryId(),
                request.name(),
                request.price(),
                request.stockQuantity(),
                request.status()));
        return ResponseEntity
                .created(URI.create("/api/inventory/products/" + productId))
                .body(new InventoryCommandResponse(productId, "CREATED"));
    }

    @PutMapping("/{productId}")
    public ResponseEntity<InventoryCommandResponse> update(@PathVariable String productId,
                                                           @Valid @RequestBody UpdateProductRequest request) {
        verifyCategoryExists(request.categoryId());
        commandGateway.sendAndWait(new UpdateProductCommand(
                UUID.randomUUID(),
                Instant.now(),
                productId,
                request.categoryId(),
                request.name(),
                request.price()));
        return ResponseEntity.accepted()
                .body(new InventoryCommandResponse(productId, "UPDATED"));
    }

    @PatchMapping("/{productId}/stock")
    public ResponseEntity<InventoryCommandResponse> adjustStock(@PathVariable String productId,
                                                                @Valid @RequestBody AdjustStockRequest request) {
        commandGateway.sendAndWait(new AdjustStockCommand(
                UUID.randomUUID(),
                Instant.now(),
                productId,
                request.delta(),
                request.reason()));
        return ResponseEntity.accepted()
                .body(new InventoryCommandResponse(productId, "STOCK_ADJUSTED"));
    }

    @PatchMapping("/{productId}/status")
    public ResponseEntity<InventoryCommandResponse> changeStatus(@PathVariable String productId,
                                                                 @Valid @RequestBody ChangeProductStatusRequest request) {
        commandGateway.sendAndWait(new ChangeProductStatusCommand(
                UUID.randomUUID(),
                Instant.now(),
                productId,
                request.status()));
        return ResponseEntity.accepted()
                .body(new InventoryCommandResponse(productId, "STATUS_CHANGED"));
    }

    private void verifyCategoryExists(String categoryId) {
        queryGateway.query(
                new GetCategoryByIdQuery(categoryId),
                ResponseTypes.instanceOf(CategoryResponse.class)).join();
    }
}
