package com.enset.ordermanagement.order.api;

import com.enset.ordermanagement.order.client.CustomerClient;
import com.enset.ordermanagement.order.client.InventoryClient;
import com.enset.ordermanagement.order.command.AbandonOrderCommand;
import com.enset.ordermanagement.order.command.ActivateOrderCommand;
import com.enset.ordermanagement.order.command.AddOrderLineCommand;
import com.enset.ordermanagement.order.command.CreateOrderCommand;
import com.enset.ordermanagement.order.command.DeliverOrderCommand;
import com.enset.ordermanagement.order.command.ShipOrderCommand;
import com.enset.ordermanagement.order.command.StartPreparationCommand;
import com.enset.ordermanagement.order.domain.OrderLine;
import jakarta.validation.Valid;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
public class OrderCommandController {

    private final CommandGateway commandGateway;
    private final CustomerClient customerClient;
    private final InventoryClient inventoryClient;

    public OrderCommandController(CommandGateway commandGateway,
                                  CustomerClient customerClient,
                                  InventoryClient inventoryClient) {
        this.commandGateway = commandGateway;
        this.customerClient = customerClient;
        this.inventoryClient = inventoryClient;
    }

    @PostMapping
    public ResponseEntity<OrderCommandResponse> create(@Valid @RequestBody CreateOrderRequest request) {
        CustomerClient.CustomerSnapshot customer = customerClient.requireActiveCustomer(request.customerId());
        List<OrderLine> lines = request.lines().stream()
                .map(this::resolveOrderLine)
                .toList();

        String orderId = UUID.randomUUID().toString();
        commandGateway.sendAndWait(new CreateOrderCommand(
                UUID.randomUUID(),
                Instant.now(),
                orderId,
                customer.customerId(),
                customer.name(),
                request.orderDate(),
                request.deliveryDate(),
                request.deliveryAddress(),
                lines));

        return ResponseEntity
                .created(URI.create("/api/orders/" + orderId))
                .body(new OrderCommandResponse(orderId, "CREATED"));
    }

    @PostMapping("/{orderId}/lines")
    public ResponseEntity<OrderCommandResponse> addLine(@PathVariable String orderId,
                                                        @Valid @RequestBody OrderLineRequest request) {
        OrderLine line = resolveOrderLine(request);
        commandGateway.sendAndWait(new AddOrderLineCommand(
                UUID.randomUUID(),
                Instant.now(),
                orderId,
                line));
        return ResponseEntity.accepted()
                .body(new OrderCommandResponse(orderId, "LINE_ADDED"));
    }

    @PostMapping("/{orderId}/activate")
    public ResponseEntity<OrderCommandResponse> activate(@PathVariable String orderId) {
        commandGateway.sendAndWait(new ActivateOrderCommand(
                UUID.randomUUID(),
                Instant.now(),
                orderId));
        return ResponseEntity.accepted()
                .body(new OrderCommandResponse(orderId, "ACTIVATION_REQUESTED"));
    }

    @PostMapping("/{orderId}/abandon")
    public ResponseEntity<OrderCommandResponse> abandon(@PathVariable String orderId,
                                                        @Valid @RequestBody(required = false) AbandonOrderRequest request) {
        String reason = request == null ? null : request.reason();
        commandGateway.sendAndWait(new AbandonOrderCommand(
                UUID.randomUUID(),
                Instant.now(),
                orderId,
                reason,
                false));
        return ResponseEntity.accepted()
                .body(new OrderCommandResponse(orderId, "ABANDONED"));
    }

    @PostMapping("/{orderId}/prepare")
    public ResponseEntity<OrderCommandResponse> prepare(@PathVariable String orderId) {
        commandGateway.sendAndWait(new StartPreparationCommand(
                UUID.randomUUID(),
                Instant.now(),
                orderId));
        return ResponseEntity.accepted()
                .body(new OrderCommandResponse(orderId, "IN_PREPARATION"));
    }

    @PostMapping("/{orderId}/ship")
    public ResponseEntity<OrderCommandResponse> ship(@PathVariable String orderId) {
        commandGateway.sendAndWait(new ShipOrderCommand(
                UUID.randomUUID(),
                Instant.now(),
                orderId));
        return ResponseEntity.accepted()
                .body(new OrderCommandResponse(orderId, "SHIPPED"));
    }

    @PostMapping("/{orderId}/deliver")
    public ResponseEntity<OrderCommandResponse> deliver(@PathVariable String orderId) {
        commandGateway.sendAndWait(new DeliverOrderCommand(
                UUID.randomUUID(),
                Instant.now(),
                orderId));
        return ResponseEntity.accepted()
                .body(new OrderCommandResponse(orderId, "DELIVERED"));
    }

    private OrderLine resolveOrderLine(OrderLineRequest lineRequest) {
        InventoryClient.ProductSnapshot product = inventoryClient.requireOrderableProduct(lineRequest.productId());
        BigDecimal discount = lineRequest.discountPercent() == null ? BigDecimal.ZERO : lineRequest.discountPercent();
        return new OrderLine(
                UUID.randomUUID().toString(),
                product.productId(),
                product.name(),
                lineRequest.quantity(),
                product.price(),
                discount);
    }
}
