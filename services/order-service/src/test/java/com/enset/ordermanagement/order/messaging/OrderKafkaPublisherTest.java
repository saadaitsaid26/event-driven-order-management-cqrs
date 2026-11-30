package com.enset.ordermanagement.order.messaging;

import com.enset.ordermanagement.contracts.KafkaTopics;
import com.enset.ordermanagement.contracts.OrderEventTypes;
import com.enset.ordermanagement.contracts.OrderIntegrationEvent;
import com.enset.ordermanagement.order.domain.OrderLine;
import com.enset.ordermanagement.order.event.OrderActivatedEvent;
import com.enset.ordermanagement.order.event.OrderCreatedEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderKafkaPublisherTest {

    @Test
    @SuppressWarnings("unchecked")
    void mapsAndPublishesOrderIntegrationEvents() {
        KafkaTemplate<String, OrderIntegrationEvent> kafkaTemplate = mock(KafkaTemplate.class);
        when(kafkaTemplate.send(any(), any(), any()))
                .thenReturn(CompletableFuture.completedFuture(mock(SendResult.class)));

        OrderKafkaPublisher publisher = new OrderKafkaPublisher(kafkaTemplate, true);
        UUID eventId = UUID.randomUUID();
        Instant now = Instant.parse("2026-03-01T10:00:00Z");

        publisher.on(new OrderCreatedEvent(
                eventId, now, "ord-1", "cust-1", "Alice",
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 4),
                "Casablanca",
                List.of(new OrderLine("l1", "p1", "Laptop", 2, new BigDecimal("500.00"), BigDecimal.ZERO)),
                new BigDecimal("1000.00"), "EUR"));

        publisher.on(new OrderActivatedEvent(
                UUID.randomUUID(), now.plusSeconds(5), "ord-1", "cust-1",
                new BigDecimal("1000.00"), "EUR"));

        ArgumentCaptor<OrderIntegrationEvent> captor = ArgumentCaptor.forClass(OrderIntegrationEvent.class);
        verify(kafkaTemplate, times(2)).send(eq(KafkaTopics.ORDER_EVENTS), eq("ord-1"), captor.capture());

        OrderIntegrationEvent created = captor.getAllValues().getFirst();
        assertThat(created.eventId()).isEqualTo(eventId);
        assertThat(created.eventType()).isEqualTo(OrderEventTypes.ORDER_CREATED);
        assertThat(created.schemaVersion()).isEqualTo(1);
        assertThat(created.totalAmount()).isEqualByComparingTo("1000.00");
        assertThat(created.currency()).isEqualTo("EUR");
        assertThat(created.lines()).hasSize(1);

        OrderIntegrationEvent activated = captor.getAllValues().get(1);
        assertThat(activated.eventType()).isEqualTo(OrderEventTypes.ORDER_ACTIVATED);
    }
}
