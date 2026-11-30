package com.enset.ordermanagement.order.query;

import com.enset.ordermanagement.order.domain.OrderLine;
import com.enset.ordermanagement.order.domain.OrderStatus;
import com.enset.ordermanagement.order.event.OrderAbandonedEvent;
import com.enset.ordermanagement.order.event.OrderActivatedEvent;
import com.enset.ordermanagement.order.event.OrderActivationRequestedEvent;
import com.enset.ordermanagement.order.event.OrderCreatedEvent;
import com.enset.ordermanagement.order.event.OrderDeliveredEvent;
import com.enset.ordermanagement.order.event.OrderInPreparationEvent;
import com.enset.ordermanagement.order.event.OrderLineAddedEvent;
import com.enset.ordermanagement.order.event.OrderShippedEvent;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Idempotent tracking processor projecting order domain events into MySQL summary,
 * detail, line and history views.
 */
@Component
@ProcessingGroup("order-projection")
public class OrderProjection {

    private final OrderSummaryRepository summaryRepository;
    private final OrderDetailRepository detailRepository;
    private final OrderHistoryRepository historyRepository;

    public OrderProjection(OrderSummaryRepository summaryRepository,
                           OrderDetailRepository detailRepository,
                           OrderHistoryRepository historyRepository) {
        this.summaryRepository = summaryRepository;
        this.detailRepository = detailRepository;
        this.historyRepository = historyRepository;
    }

    @EventHandler
    @Transactional
    public void on(OrderCreatedEvent event) {
        if (summaryRepository.findById(event.orderId()).isEmpty()) {
            summaryRepository.save(new OrderSummaryView(
                    event.orderId(),
                    event.customerId(),
                    event.customerName(),
                    event.orderDate(),
                    event.deliveryDate(),
                    event.deliveryAddress(),
                    OrderStatus.CREATED,
                    event.totalAmount(),
                    event.currency(),
                    event.lines().size(),
                    event.occurredAt()));
        }

        OrderDetailView detail = detailRepository.findById(event.orderId())
                .orElseGet(() -> new OrderDetailView(
                        event.orderId(),
                        event.customerId(),
                        event.customerName(),
                        event.orderDate(),
                        event.deliveryDate(),
                        event.deliveryAddress(),
                        OrderStatus.CREATED,
                        event.totalAmount(),
                        event.currency(),
                        event.occurredAt(),
                        event.occurredAt()));
        for (OrderLine line : event.lines()) {
            detail.addLineIfAbsent(new OrderLineView(
                    line.lineId(),
                    detail,
                    line.productId(),
                    line.productName(),
                    line.quantity(),
                    line.unitPrice(),
                    line.discountPercent(),
                    line.lineTotal()));
        }
        detailRepository.save(detail);

        appendHistory(event.eventId(), event.orderId(), "OrderCreatedEvent", event.occurredAt(),
                "Order created for customer " + event.customerName() + " (" + event.totalAmount() + " " + event.currency() + ")");
    }

    @EventHandler
    @Transactional
    public void on(OrderLineAddedEvent event) {
        summaryRepository.findById(event.orderId()).ifPresent(summary -> {
            summary.applyTotals(event.updatedTotalAmount(), event.updatedLineCount(), event.occurredAt());
            summaryRepository.save(summary);
        });
        detailRepository.findById(event.orderId()).ifPresent(detail -> {
            OrderLine line = event.line();
            detail.addLineIfAbsent(new OrderLineView(
                    line.lineId(),
                    detail,
                    line.productId(),
                    line.productName(),
                    line.quantity(),
                    line.unitPrice(),
                    line.discountPercent(),
                    line.lineTotal()));
            detail.applyTotals(event.updatedTotalAmount(), event.occurredAt());
            detailRepository.save(detail);
        });
        appendHistory(event.eventId(), event.orderId(), "OrderLineAddedEvent", event.occurredAt(),
                "Added line for product " + event.line().productName() + " (qty " + event.line().quantity() + ")");
    }

    @EventHandler
    @Transactional
    public void on(OrderActivationRequestedEvent event) {
        appendHistory(event.eventId(), event.orderId(), "OrderActivationRequestedEvent", event.occurredAt(),
                "Stock reservation requested for " + event.lines().size() + " line(s)");
    }

    @EventHandler
    @Transactional
    public void on(OrderActivatedEvent event) {
        updateStatus(event.orderId(), OrderStatus.ACTIVATED, null, event.occurredAt());
        appendHistory(event.eventId(), event.orderId(), "OrderActivatedEvent", event.occurredAt(),
                "Order activated after stock reservation");
    }

    @EventHandler
    @Transactional
    public void on(OrderAbandonedEvent event) {
        updateStatus(event.orderId(), OrderStatus.ABANDONED, event.reason(), event.occurredAt());
        appendHistory(event.eventId(), event.orderId(), "OrderAbandonedEvent", event.occurredAt(),
                "Order abandoned: " + event.reason());
    }

    @EventHandler
    @Transactional
    public void on(OrderInPreparationEvent event) {
        updateStatus(event.orderId(), OrderStatus.IN_PREPARATION, null, event.occurredAt());
        appendHistory(event.eventId(), event.orderId(), "OrderInPreparationEvent", event.occurredAt(),
                "Order moved to preparation");
    }

    @EventHandler
    @Transactional
    public void on(OrderShippedEvent event) {
        updateStatus(event.orderId(), OrderStatus.SHIPPED, null, event.occurredAt());
        appendHistory(event.eventId(), event.orderId(), "OrderShippedEvent", event.occurredAt(),
                "Order shipped");
    }

    @EventHandler
    @Transactional
    public void on(OrderDeliveredEvent event) {
        updateStatus(event.orderId(), OrderStatus.DELIVERED, null, event.occurredAt());
        appendHistory(event.eventId(), event.orderId(), "OrderDeliveredEvent", event.occurredAt(),
                "Order delivered");
    }

    private void updateStatus(String orderId, OrderStatus status, String failureReason, Instant occurredAt) {
        summaryRepository.findById(orderId).ifPresent(summary -> {
            summary.applyStatus(status, occurredAt);
            summaryRepository.save(summary);
        });
        detailRepository.findById(orderId).ifPresent(detail -> {
            detail.applyStatus(status, failureReason, occurredAt);
            detailRepository.save(detail);
        });
    }

    private void appendHistory(UUID eventId, String orderId, String eventType, Instant occurredAt, String description) {
        if (!historyRepository.existsByEventId(eventId.toString())) {
            historyRepository.save(new OrderHistoryView(eventId, orderId, eventType, occurredAt, description));
        }
    }
}
