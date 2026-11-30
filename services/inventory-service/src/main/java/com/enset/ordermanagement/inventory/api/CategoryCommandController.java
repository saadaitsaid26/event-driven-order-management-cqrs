package com.enset.ordermanagement.inventory.api;

import com.enset.ordermanagement.inventory.command.CreateCategoryCommand;
import com.enset.ordermanagement.inventory.command.UpdateCategoryCommand;
import jakarta.validation.Valid;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/api/inventory/categories")
public class CategoryCommandController {

    private final CommandGateway commandGateway;

    public CategoryCommandController(CommandGateway commandGateway) {
        this.commandGateway = commandGateway;
    }

    @PostMapping
    public ResponseEntity<InventoryCommandResponse> create(@Valid @RequestBody CreateCategoryRequest request) {
        String categoryId = UUID.randomUUID().toString();
        commandGateway.sendAndWait(new CreateCategoryCommand(
                UUID.randomUUID(),
                Instant.now(),
                categoryId,
                request.name(),
                request.description()));
        return ResponseEntity
                .created(URI.create("/api/inventory/categories/" + categoryId))
                .body(new InventoryCommandResponse(categoryId, "CREATED"));
    }

    @PutMapping("/{categoryId}")
    public ResponseEntity<InventoryCommandResponse> update(@PathVariable String categoryId,
                                                           @Valid @RequestBody UpdateCategoryRequest request) {
        commandGateway.sendAndWait(new UpdateCategoryCommand(
                UUID.randomUUID(),
                Instant.now(),
                categoryId,
                request.name(),
                request.description()));
        return ResponseEntity.accepted()
                .body(new InventoryCommandResponse(categoryId, "UPDATED"));
    }
}
