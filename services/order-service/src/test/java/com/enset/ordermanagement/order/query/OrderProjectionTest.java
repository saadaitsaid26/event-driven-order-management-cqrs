package com.enset.ordermanagement.order.query;

import com.enset.ordermanagement.order.domain.OrderLine;
import com.enset.ordermanagement.order.domain.OrderStatus;
import com.enset.ordermanagement.order.event.OrderActivatedEvent;
import com.enset.ordermanagement.order.event.OrderCreatedEvent;
import com.enset.ordermanagement.order.event.OrderDeliveredEvent;
import com.enset.ordermanagement.order.event.OrderInPreparationEvent;
import com.enset.ordermanagement.order.event.OrderShippedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(OrderProjection.class)
class OrderProjectionTest {

    private static final Instant T0 = Instant.parse("2026-03-01T10:00:00Z");

    @Autowired
    private OrderProjection projection;

    @Autowired
    private OrderSummaryRepository summaryRepository;

    @Autowired
    private OrderDetailRepository detailRepository;

    @Autowired
    private OrderHistoryRepository historyRepository;

    @Test
    void projectsOrderLifecycleAndHistoryIdempotently() {
        List<OrderLine> lines = List.of(
                new OrderLine("l1", "p1", "Laptop", 2, new BigDecimal("500.00"), new BigDecimal("10.00"))
        );
        OrderCreatedEvent created = new OrderCreatedEvent(
                UUID.fromString("11111111-1111-1111-1111-111111111111"),
                T0, "ord-1", "cust-1", "Alice",
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 4),
                "Casablanca", lines, new BigDecimal("900.00"), "EUR");

        projection.on(created);
        projection.on(created);

        assertThat(summaryRepository.findById("ord-1")).isPresent()
                .get()
                .satisfies(s -> {
                    assertThat(s.getStatus()).isEqualTo(OrderStatus.CREATED);
                    assertThat(s.getTotalAmount()).isEqualByComparingTo("900.00");
                });
        assertThat(detailRepository.findById("ord-1").orElseThrow().getLines()).hasSize(1);
        assertThat(historyRepository.findByOrderIdOrderByOccurredAtAscHistoryIdAsc("ord-1")).hasSize(1);

        projection.on(new OrderActivatedEvent(UUID.randomUUID(), T0.plusSeconds(10), "ord-1", "cust-1", new BigDecimal("900.00"), "EUR"));
        projection.on(new OrderInPreparationEvent(UUID.randomUUID(), T0.plusSeconds(20), "ord-1", "cust-1", new BigDecimal("900.00"), "EUR"));
        projection.on(new OrderShippedEvent(UUID.randomUUID(), T0.plusSeconds(30), "ord-1", "cust-1", new BigDecimal("900.00"), "EUR"));
        projection.on(new OrderDeliveredEvent(UUID.randomUUID(), T0.plusSeconds(40), "ord-1", "cust-1", new BigDecimal("900.00"), "EUR"));

        assertThat(summaryRepository.search("cust-1", OrderStatus.DELIVERED)).hasSize(1);
        assertThat(historyRepository.findByOrderIdOrderByOccurredAtAscHistoryIdAsc("ord-1")).hasSize(5);
    }
}
