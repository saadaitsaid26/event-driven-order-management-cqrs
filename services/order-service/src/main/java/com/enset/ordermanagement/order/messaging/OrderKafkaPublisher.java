package com.enset.ordermanagement.order.messaging;

import com.enset.ordermanagement.contracts.KafkaTopics;
import com.enset.ordermanagement.contracts.OrderEventTypes;
import com.enset.ordermanagement.contracts.OrderIntegrationEvent;
import com.enset.ordermanagement.contracts.OrderLinePayload;
import com.enset.ordermanagement.order.domain.OrderLine;
import com.enset.ordermanagement.order.domain.OrderStatus;
import com.enset.ordermanagement.order.event.OrderAbandonedEvent;
import com.enset.ordermanagement.order.event.OrderActivatedEvent;
import com.enset.ordermanagement.order.event.OrderCreatedEvent;
import com.enset.ordermanagement.order.event.OrderDeliveredEvent;
import com.enset.ordermanagement.order.event.OrderInPreparationEvent;
import com.enset.ordermanagement.order.event.OrderShippedEvent;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Tracking processor bridging Order domain events from Axon Server into versioned
 * Kafka integration events. Synchronous send acknowledgement ensures Axon does not
 * advance its tracking token if Kafka publishing fails (at-least-once delivery).
 */
@Component
@ProcessingGroup("order-kafka-publisher")
public class OrderKafkaPublisher {

    private final KafkaTemplate<String, OrderIntegrationEvent> kafkaTemplate;
    private final boolean publishingEnabled;

    public OrderKafkaPublisher(
            KafkaTemplate<String, OrderIntegrationEvent> kafkaTemplate,
            @Value("${app.kafka.publishing-enabled:true}") boolean publishingEnabled) {
        this.kafkaTemplate = kafkaTemplate;
        this.publishingEnabled = publishingEnabled;
    }

    @EventHandler
    public void on(OrderCreatedEvent event) {
        List<OrderLinePayload> lines = event.lines().stream()
                .map(OrderLine::toPayload)
                .toList();
        publish(new OrderIntegrationEvent(
                event.eventId(),
                OrderEventTypes.ORDER_CREATED,
                OrderIntegrationEvent.CURRENT_SCHEMA_VERSION,
                event.orderId(),
                event.occurredAt(),
                event.customerId(),
                OrderStatus.CREATED.name(),
                event.totalAmount(),
                event.currency(),
                lines,
                null));
    }

    @EventHandler
    public void on(OrderActivatedEvent event) {
        publish(new OrderIntegrationEvent(
                event.eventId(),
                OrderEventTypes.ORDER_ACTIVATED,
                OrderIntegrationEvent.CURRENT_SCHEMA_VERSION,
                event.orderId(),
                event.occurredAt(),
                event.customerId(),
                OrderStatus.ACTIVATED.name(),
                event.totalAmount(),
                event.currency(),
                List.of(),
                null));
    }

    @EventHandler
    public void on(OrderAbandonedEvent event) {
        publish(new OrderIntegrationEvent(
                event.eventId(),
                OrderEventTypes.ORDER_ABANDONED,
                OrderIntegrationEvent.CURRENT_SCHEMA_VERSION,
                event.orderId(),
                event.occurredAt(),
                event.customerId(),
                OrderStatus.ABANDONED.name(),
                event.totalAmount(),
                event.currency(),
                List.of(),
                event.reason()));
    }

    @EventHandler
    public void on(OrderInPreparationEvent event) {
        publish(new OrderIntegrationEvent(
                event.eventId(),
                OrderEventTypes.ORDER_IN_PREPARATION,
                OrderIntegrationEvent.CURRENT_SCHEMA_VERSION,
                event.orderId(),
                event.occurredAt(),
                event.customerId(),
                OrderStatus.IN_PREPARATION.name(),
                event.totalAmount(),
                event.currency(),
                List.of(),
                null));
    }

    @EventHandler
    public void on(OrderShippedEvent event) {
        publish(new OrderIntegrationEvent(
                event.eventId(),
                OrderEventTypes.ORDER_SHIPPED,
                OrderIntegrationEvent.CURRENT_SCHEMA_VERSION,
                event.orderId(),
                event.occurredAt(),
                event.customerId(),
                OrderStatus.SHIPPED.name(),
                event.totalAmount(),
                event.currency(),
                List.of(),
                null));
    }

    @EventHandler
    public void on(OrderDeliveredEvent event) {
        publish(new OrderIntegrationEvent(
                event.eventId(),
                OrderEventTypes.ORDER_DELIVERED,
                OrderIntegrationEvent.CURRENT_SCHEMA_VERSION,
                event.orderId(),
                event.occurredAt(),
                event.customerId(),
                OrderStatus.DELIVERED.name(),
                event.totalAmount(),
                event.currency(),
                List.of(),
                null));
    }

    private void publish(OrderIntegrationEvent integrationEvent) {
        if (!publishingEnabled) {
            return;
        }
        try {
            kafkaTemplate.send(KafkaTopics.ORDER_EVENTS, integrationEvent.aggregateId(), integrationEvent)
                    .get(10, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while publishing order event to Kafka", ex);
        } catch (ExecutionException | TimeoutException ex) {
            throw new IllegalStateException("Failed to publish order event to Kafka: " + integrationEvent.eventType(), ex);
        }
    }
}
