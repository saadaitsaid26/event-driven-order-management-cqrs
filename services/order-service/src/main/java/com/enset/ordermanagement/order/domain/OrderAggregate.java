package com.enset.ordermanagement.order.domain;

import com.enset.ordermanagement.order.command.AbandonOrderCommand;
import com.enset.ordermanagement.order.command.ActivateOrderCommand;
import com.enset.ordermanagement.order.command.AddOrderLineCommand;
import com.enset.ordermanagement.order.command.ConfirmOrderActivationCommand;
import com.enset.ordermanagement.order.command.CreateOrderCommand;
import com.enset.ordermanagement.order.command.DeliverOrderCommand;
import com.enset.ordermanagement.order.command.ShipOrderCommand;
import com.enset.ordermanagement.order.command.StartPreparationCommand;
import com.enset.ordermanagement.order.event.OrderAbandonedEvent;
import com.enset.ordermanagement.order.event.OrderActivatedEvent;
import com.enset.ordermanagement.order.event.OrderActivationRequestedEvent;
import com.enset.ordermanagement.order.event.OrderCreatedEvent;
import com.enset.ordermanagement.order.event.OrderDeliveredEvent;
import com.enset.ordermanagement.order.event.OrderInPreparationEvent;
import com.enset.ordermanagement.order.event.OrderLineAddedEvent;
import com.enset.ordermanagement.order.event.OrderShippedEvent;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

/**
 * Event-sourced order aggregate enforcing totals, discount bounds and strict
 * status transitions across the order lifecycle.
 */
@Aggregate
public class OrderAggregate {

    @AggregateIdentifier
    private String orderId;
    private String customerId;
    private String customerName;
    private LocalDate orderDate;
    private LocalDate deliveryDate;
    private String deliveryAddress;
    private OrderStatus status;
    private boolean activationRequested;
    private final List<OrderLine> lines = new ArrayList<>();
    private BigDecimal totalAmount;
    private String currency;

    protected OrderAggregate() {
    }

    @CommandHandler
    public OrderAggregate(CreateOrderCommand command) {
        String orderId = OrderValidation.requiredText(command.orderId(), "Order ID");
        String customerId = OrderValidation.requiredText(command.customerId(), "Customer ID");
        String customerName = OrderValidation.requiredText(command.customerName(), "Customer name");
        String deliveryAddress = OrderValidation.requiredText(command.deliveryAddress(), "Delivery address");
        LocalDate orderDate = command.orderDate() == null ? LocalDate.now() : command.orderDate();
        LocalDate deliveryDate = OrderValidation.validateDeliveryDate(orderDate, command.deliveryDate());
        List<OrderLine> lines = OrderValidation.nonEmptyLines(command.lines());
        BigDecimal totalAmount = OrderValidation.sumTotals(lines);

        apply(new OrderCreatedEvent(
                OrderValidation.eventId(command.eventId()),
                OrderValidation.occurredAt(command.occurredAt()),
                orderId,
                customerId,
                customerName,
                orderDate,
                deliveryDate,
                deliveryAddress,
                lines,
                totalAmount,
                OrderValidation.DEFAULT_CURRENCY));
    }

    @CommandHandler
    public void handle(AddOrderLineCommand command) {
        requireStatus(OrderStatus.CREATED, "add order lines");
        if (activationRequested) {
            throw new IllegalStateException("Cannot add lines while order activation is in progress");
        }
        if (command.line() == null) {
            throw new IllegalArgumentException("Order line is required");
        }
        List<OrderLine> updatedLines = new ArrayList<>(lines);
        updatedLines.add(command.line());
        BigDecimal updatedTotal = OrderValidation.sumTotals(updatedLines);

        apply(new OrderLineAddedEvent(
                OrderValidation.eventId(command.eventId()),
                OrderValidation.occurredAt(command.occurredAt()),
                orderId,
                command.line(),
                updatedTotal,
                updatedLines.size()));
    }

    @CommandHandler
    public void handle(ActivateOrderCommand command) {
        requireStatus(OrderStatus.CREATED, "activate");
        if (activationRequested) {
            throw new IllegalStateException("Order activation is already in progress");
        }
        apply(new OrderActivationRequestedEvent(
                OrderValidation.eventId(command.eventId()),
                OrderValidation.occurredAt(command.occurredAt()),
                orderId,
                List.copyOf(lines)));
    }

    @CommandHandler
    public void handle(ConfirmOrderActivationCommand command) {
        requireStatus(OrderStatus.CREATED, "confirm activation");
        if (!activationRequested) {
            throw new IllegalStateException("Order activation was not requested");
        }
        apply(new OrderActivatedEvent(
                OrderValidation.eventId(command.eventId()),
                OrderValidation.occurredAt(command.occurredAt()),
                orderId,
                customerId,
                totalAmount,
                currency));
    }

    @CommandHandler
    public void handle(AbandonOrderCommand command) {
        requireStatus(OrderStatus.CREATED, "abandon");
        if (activationRequested && !command.compensation()) {
            throw new IllegalStateException("Cannot manually abandon order while activation is in progress");
        }
        String reason = command.reason() == null || command.reason().isBlank()
                ? "Abandoned by request"
                : command.reason().trim();

        apply(new OrderAbandonedEvent(
                OrderValidation.eventId(command.eventId()),
                OrderValidation.occurredAt(command.occurredAt()),
                orderId,
                customerId,
                totalAmount,
                currency,
                reason));
    }

    @CommandHandler
    public void handle(StartPreparationCommand command) {
        requireStatus(OrderStatus.ACTIVATED, "start preparation");
        apply(new OrderInPreparationEvent(
                OrderValidation.eventId(command.eventId()),
                OrderValidation.occurredAt(command.occurredAt()),
                orderId,
                customerId,
                totalAmount,
                currency));
    }

    @CommandHandler
    public void handle(ShipOrderCommand command) {
        requireStatus(OrderStatus.IN_PREPARATION, "ship");
        apply(new OrderShippedEvent(
                OrderValidation.eventId(command.eventId()),
                OrderValidation.occurredAt(command.occurredAt()),
                orderId,
                customerId,
                totalAmount,
                currency));
    }

    @CommandHandler
    public void handle(DeliverOrderCommand command) {
        requireStatus(OrderStatus.SHIPPED, "deliver");
        apply(new OrderDeliveredEvent(
                OrderValidation.eventId(command.eventId()),
                OrderValidation.occurredAt(command.occurredAt()),
                orderId,
                customerId,
                totalAmount,
                currency));
    }

    @EventSourcingHandler
    public void on(OrderCreatedEvent event) {
        this.orderId = event.orderId();
        this.customerId = event.customerId();
        this.customerName = event.customerName();
        this.orderDate = event.orderDate();
        this.deliveryDate = event.deliveryDate();
        this.deliveryAddress = event.deliveryAddress();
        this.status = OrderStatus.CREATED;
        this.activationRequested = false;
        this.lines.clear();
        this.lines.addAll(event.lines());
        this.totalAmount = event.totalAmount();
        this.currency = event.currency();
    }

    @EventSourcingHandler
    public void on(OrderLineAddedEvent event) {
        this.lines.add(event.line());
        this.totalAmount = event.updatedTotalAmount();
    }

    @EventSourcingHandler
    public void on(OrderActivationRequestedEvent event) {
        this.activationRequested = true;
    }

    @EventSourcingHandler
    public void on(OrderActivatedEvent event) {
        this.status = OrderStatus.ACTIVATED;
        this.activationRequested = false;
    }

    @EventSourcingHandler
    public void on(OrderAbandonedEvent event) {
        this.status = OrderStatus.ABANDONED;
        this.activationRequested = false;
    }

    @EventSourcingHandler
    public void on(OrderInPreparationEvent event) {
        this.status = OrderStatus.IN_PREPARATION;
    }

    @EventSourcingHandler
    public void on(OrderShippedEvent event) {
        this.status = OrderStatus.SHIPPED;
    }

    @EventSourcingHandler
    public void on(OrderDeliveredEvent event) {
        this.status = OrderStatus.DELIVERED;
    }

    private void requireStatus(OrderStatus expected, String action) {
        if (this.status != expected) {
            throw new IllegalStateException(
                    "Cannot " + action + " order " + orderId + " in status " + this.status
                            + " (expected " + expected + ")");
        }
    }
}
