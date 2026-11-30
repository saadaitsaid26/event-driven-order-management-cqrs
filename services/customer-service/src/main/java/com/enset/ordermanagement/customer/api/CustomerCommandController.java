package com.enset.ordermanagement.customer.api;

import com.enset.ordermanagement.customer.command.CreateCustomerCommand;
import com.enset.ordermanagement.customer.command.DeactivateCustomerCommand;
import com.enset.ordermanagement.customer.command.UpdateCustomerCommand;
import jakarta.validation.Valid;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.Instant;
import java.util.UUID;

/**
 * Command-side REST controller dispatching customer lifecycle commands via Axon.
 */
@RestController
@RequestMapping("/api/customers")
public class CustomerCommandController {

    private final CommandGateway commandGateway;

    public CustomerCommandController(CommandGateway commandGateway) {
        this.commandGateway = commandGateway;
    }

    @PostMapping
    public ResponseEntity<CustomerCommandResponse> create(@Valid @RequestBody CreateCustomerRequest request) {
        String customerId = UUID.randomUUID().toString();
        commandGateway.sendAndWait(new CreateCustomerCommand(
                UUID.randomUUID(),
                Instant.now(),
                customerId,
                request.name(),
                request.address(),
                request.email(),
                request.phone()));
        return ResponseEntity
                .created(URI.create("/api/customers/" + customerId))
                .body(new CustomerCommandResponse(customerId, "CREATED"));
    }

    @PutMapping("/{customerId}")
    public ResponseEntity<CustomerCommandResponse> update(@PathVariable String customerId,
                                                          @Valid @RequestBody UpdateCustomerRequest request) {
        commandGateway.sendAndWait(new UpdateCustomerCommand(
                UUID.randomUUID(),
                Instant.now(),
                customerId,
                request.name(),
                request.address(),
                request.email(),
                request.phone()));
        return ResponseEntity.accepted()
                .body(new CustomerCommandResponse(customerId, "UPDATED"));
    }

    @DeleteMapping("/{customerId}")
    public ResponseEntity<CustomerCommandResponse> deactivate(@PathVariable String customerId) {
        commandGateway.sendAndWait(new DeactivateCustomerCommand(
                UUID.randomUUID(),
                Instant.now(),
                customerId));
        return ResponseEntity.accepted()
                .body(new CustomerCommandResponse(customerId, "DEACTIVATED"));
    }
}
