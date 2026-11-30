package com.enset.ordermanagement.order.saga;

import com.enset.ordermanagement.contracts.inventory.ReleaseStockCommand;
import com.enset.ordermanagement.contracts.inventory.ReserveStockCommand;
import com.enset.ordermanagement.contracts.inventory.StockReservationFailedEvent;
import com.enset.ordermanagement.contracts.inventory.StockReservedEvent;
import com.enset.ordermanagement.order.command.AbandonOrderCommand;
import com.enset.ordermanagement.order.command.ConfirmOrderActivationCommand;
import com.enset.ordermanagement.order.domain.OrderLine;
import com.enset.ordermanagement.order.event.OrderActivationRequestedEvent;
import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnore;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.modelling.saga.SagaEventHandler;
import org.axonframework.modelling.saga.SagaLifecycle;
import org.axonframework.modelling.saga.StartSaga;
import org.axonframework.spring.stereotype.Saga;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.Serializable;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Coordinates distributed stock reservation across Inventory-Service when an order
 * requests activation. Compensates all reserved lines and abandons the order on failure.
 */
@JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY)
@Saga
public class OrderActivationSaga implements Serializable {

    @JsonIgnore
    private transient CommandGateway commandGateway;

    private String orderId;
    private Map<String, ReservedItem> itemsByReservation = new HashMap<>();
    private Set<String> pendingReservationIds = new HashSet<>();
    private Set<String> successfulReservationIds = new HashSet<>();
    private boolean failed;
    private String failureReason;

    public OrderActivationSaga() {
    }

    @Autowired
    public void setCommandGateway(CommandGateway commandGateway) {
        this.commandGateway = commandGateway;
    }

    @StartSaga
    @SagaEventHandler(associationProperty = "orderId")
    public void on(OrderActivationRequestedEvent event) {
        this.orderId = event.orderId();
        this.failed = false;

        for (OrderLine line : event.lines()) {
            String reservationId = event.orderId() + ":" + line.lineId();
            itemsByReservation.put(reservationId, new ReservedItem(line.productId(), line.quantity()));
            pendingReservationIds.add(reservationId);
            SagaLifecycle.associateWith("reservationId", reservationId);
        }

        for (Map.Entry<String, ReservedItem> entry : itemsByReservation.entrySet()) {
            if (failed) {
                pendingReservationIds.remove(entry.getKey());
                continue;
            }
            ReservedItem item = entry.getValue();
            try {
                commandGateway.sendAndWait(new ReserveStockCommand(
                        UUID.randomUUID(),
                        Instant.now(),
                        entry.getKey(),
                        orderId,
                        item.productId(),
                        item.quantity()));
            } catch (RuntimeException ex) {
                pendingReservationIds.remove(entry.getKey());
                markFailure("Stock reservation dispatch failed for product " + item.productId() + ": " + ex.getMessage());
            }
        }

        if (failed && pendingReservationIds.isEmpty()) {
            compensateAndAbandon();
        }
    }

    @SagaEventHandler(associationProperty = "reservationId")
    public void on(StockReservedEvent event) {
        if (!pendingReservationIds.remove(event.reservationId())) {
            return;
        }
        if (failed) {
            releaseReservation(event.reservationId());
            if (pendingReservationIds.isEmpty()) {
                compensateAndAbandon();
            }
            return;
        }

        successfulReservationIds.add(event.reservationId());
        if (pendingReservationIds.isEmpty()) {
            commandGateway.send(new ConfirmOrderActivationCommand(
                    UUID.randomUUID(),
                    Instant.now(),
                    orderId));
            SagaLifecycle.end();
        }
    }

    @SagaEventHandler(associationProperty = "reservationId")
    public void on(StockReservationFailedEvent event) {
        if (!pendingReservationIds.remove(event.reservationId())) {
            return;
        }
        markFailure(event.reason());
        releaseSuccessfulReservations();
        if (pendingReservationIds.isEmpty()) {
            compensateAndAbandon();
        }
    }

    private void markFailure(String reason) {
        this.failed = true;
        if (this.failureReason == null || this.failureReason.isBlank()) {
            this.failureReason = reason == null || reason.isBlank() ? "Stock reservation failed" : reason;
        }
    }

    private void releaseSuccessfulReservations() {
        for (String reservationId : Set.copyOf(successfulReservationIds)) {
            releaseReservation(reservationId);
            successfulReservationIds.remove(reservationId);
        }
    }

    private void releaseReservation(String reservationId) {
        ReservedItem item = itemsByReservation.get(reservationId);
        if (item == null) {
            return;
        }
        commandGateway.send(new ReleaseStockCommand(
                UUID.randomUUID(),
                Instant.now(),
                reservationId,
                orderId,
                item.productId(),
                item.quantity()));
    }

    private void compensateAndAbandon() {
        releaseSuccessfulReservations();
        commandGateway.send(new AbandonOrderCommand(
                UUID.randomUUID(),
                Instant.now(),
                orderId,
                failureReason == null ? "Stock reservation failed" : failureReason,
                true));
        SagaLifecycle.end();
    }

    public record ReservedItem(String productId, int quantity) implements Serializable {
    }
}
