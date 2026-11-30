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
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderAggregateTest {

    private static final String ORDER_ID = "ord-1";
    private static final String CUSTOMER_ID = "cust-1";
    private static final UUID EVENT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final Instant T0 = Instant.parse("2026-03-01T10:00:00Z");
    private static final LocalDate ORDER_DATE = LocalDate.of(2026, 3, 1);
    private static final LocalDate DELIVERY_DATE = LocalDate.of(2026, 3, 4);

    private AggregateTestFixture<OrderAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(OrderAggregate.class);
    }

    @Test
    void createsOrderWithAccurateDiscountTotals() {
        List<OrderLine> lines = List.of(
                new OrderLine("l1", "p1", "Laptop", 2, new BigDecimal("500.00"), new BigDecimal("10.00")),
                new OrderLine("l2", "p2", "Mouse", 1, new BigDecimal("50.00"), BigDecimal.ZERO)
        );
        // 2 * 500 * 0.90 = 900.00, + 50.00 = 950.00
        fixture.givenNoPriorActivity()
                .when(new CreateOrderCommand(EVENT_ID, T0, ORDER_ID, CUSTOMER_ID, "Alice",
                        ORDER_DATE, DELIVERY_DATE, "Casablanca", lines))
                .expectEvents(new OrderCreatedEvent(EVENT_ID, T0, ORDER_ID, CUSTOMER_ID, "Alice",
                        ORDER_DATE, DELIVERY_DATE, "Casablanca", lines, new BigDecimal("950.00"), "EUR"));
    }

    @Test
    void addsOrderLineWhileCreated() {
        OrderLine extra = new OrderLine("l2", "p2", "Mouse", 2, new BigDecimal("25.00"), BigDecimal.ZERO);
        UUID addId = UUID.fromString("22222222-2222-2222-2222-222222222222");

        fixture.given(createdEvent())
                .when(new AddOrderLineCommand(addId, T0.plusSeconds(10), ORDER_ID, extra))
                .expectEvents(new OrderLineAddedEvent(addId, T0.plusSeconds(10), ORDER_ID, extra,
                        new BigDecimal("950.00"), 2));
    }

    @Test
    void executesValidLifecycleTransitions() {
        UUID e1 = UUID.fromString("22222222-2222-2222-2222-222222222222");
        UUID e2 = UUID.fromString("33333333-3333-3333-3333-333333333333");
        UUID e3 = UUID.fromString("44444444-4444-4444-4444-444444444444");
        UUID e4 = UUID.fromString("55555555-5555-5555-5555-555555555555");
        UUID e5 = UUID.fromString("66666666-6666-6666-6666-666666666666");

        fixture.given(createdEvent())
                .when(new ActivateOrderCommand(e1, T0.plusSeconds(10), ORDER_ID))
                .expectEvents(new OrderActivationRequestedEvent(e1, T0.plusSeconds(10), ORDER_ID, createdEvent().lines()));

        fixture.given(createdEvent(), new OrderActivationRequestedEvent(e1, T0.plusSeconds(10), ORDER_ID, createdEvent().lines()))
                .when(new ConfirmOrderActivationCommand(e2, T0.plusSeconds(20), ORDER_ID))
                .expectEvents(new OrderActivatedEvent(e2, T0.plusSeconds(20), ORDER_ID, CUSTOMER_ID, new BigDecimal("900.00"), "EUR"));

        fixture.given(createdEvent(),
                        new OrderActivationRequestedEvent(e1, T0.plusSeconds(10), ORDER_ID, createdEvent().lines()),
                        new OrderActivatedEvent(e2, T0.plusSeconds(20), ORDER_ID, CUSTOMER_ID, new BigDecimal("900.00"), "EUR"))
                .when(new StartPreparationCommand(e3, T0.plusSeconds(30), ORDER_ID))
                .expectEvents(new OrderInPreparationEvent(e3, T0.plusSeconds(30), ORDER_ID, CUSTOMER_ID, new BigDecimal("900.00"), "EUR"));

        fixture.given(createdEvent(),
                        new OrderActivationRequestedEvent(e1, T0.plusSeconds(10), ORDER_ID, createdEvent().lines()),
                        new OrderActivatedEvent(e2, T0.plusSeconds(20), ORDER_ID, CUSTOMER_ID, new BigDecimal("900.00"), "EUR"),
                        new OrderInPreparationEvent(e3, T0.plusSeconds(30), ORDER_ID, CUSTOMER_ID, new BigDecimal("900.00"), "EUR"))
                .when(new ShipOrderCommand(e4, T0.plusSeconds(40), ORDER_ID))
                .expectEvents(new OrderShippedEvent(e4, T0.plusSeconds(40), ORDER_ID, CUSTOMER_ID, new BigDecimal("900.00"), "EUR"));

        fixture.given(createdEvent(),
                        new OrderActivationRequestedEvent(e1, T0.plusSeconds(10), ORDER_ID, createdEvent().lines()),
                        new OrderActivatedEvent(e2, T0.plusSeconds(20), ORDER_ID, CUSTOMER_ID, new BigDecimal("900.00"), "EUR"),
                        new OrderInPreparationEvent(e3, T0.plusSeconds(30), ORDER_ID, CUSTOMER_ID, new BigDecimal("900.00"), "EUR"),
                        new OrderShippedEvent(e4, T0.plusSeconds(40), ORDER_ID, CUSTOMER_ID, new BigDecimal("900.00"), "EUR"))
                .when(new DeliverOrderCommand(e5, T0.plusSeconds(50), ORDER_ID))
                .expectEvents(new OrderDeliveredEvent(e5, T0.plusSeconds(50), ORDER_ID, CUSTOMER_ID, new BigDecimal("900.00"), "EUR"));
    }

    @Test
    void rejectsInvalidStateTransitionsAndInputs() {
        fixture.given(createdEvent())
                .when(new StartPreparationCommand(UUID.randomUUID(), T0.plusSeconds(10), ORDER_ID))
                .expectException(IllegalStateException.class);

        fixture.given(createdEvent(), new OrderAbandonedEvent(UUID.randomUUID(), T0.plusSeconds(5),
                        ORDER_ID, CUSTOMER_ID, new BigDecimal("900.00"), "EUR", "Cancelled"))
                .when(new ActivateOrderCommand(UUID.randomUUID(), T0.plusSeconds(10), ORDER_ID))
                .expectException(IllegalStateException.class);

        fixture.givenNoPriorActivity()
                .when(new CreateOrderCommand(EVENT_ID, T0, ORDER_ID, CUSTOMER_ID, "Alice",
                        ORDER_DATE, ORDER_DATE.minusDays(1), "Casablanca", createdEvent().lines()))
                .expectException(IllegalArgumentException.class);

        fixture.givenNoPriorActivity()
                .when(new CreateOrderCommand(EVENT_ID, T0, ORDER_ID, CUSTOMER_ID, "Alice",
                        ORDER_DATE, DELIVERY_DATE, "Casablanca", List.of()))
                .expectException(IllegalArgumentException.class);

        assertThatThrownBy(() -> new OrderLine("l1", "p1", "Laptop", 0, new BigDecimal("10.00"), BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new OrderLine("l1", "p1", "Laptop", 1, new BigDecimal("10.00"), new BigDecimal("120")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(new OrderLine("l1", "p1", "Laptop", 3, new BigDecimal("10.00"), new BigDecimal("15")).lineTotal())
                .isEqualByComparingTo("25.50");
    }

    @Test
    void abandonsCreatedOrder() {
        UUID abandonId = UUID.fromString("77777777-7777-7777-7777-777777777777");
        fixture.given(createdEvent())
                .when(new AbandonOrderCommand(abandonId, T0.plusSeconds(10), ORDER_ID, "Customer changed mind", false))
                .expectEvents(new OrderAbandonedEvent(abandonId, T0.plusSeconds(10), ORDER_ID, CUSTOMER_ID,
                        new BigDecimal("900.00"), "EUR", "Customer changed mind"));
    }

    private OrderCreatedEvent createdEvent() {
        List<OrderLine> lines = List.of(
                new OrderLine("l1", "p1", "Laptop", 2, new BigDecimal("500.00"), new BigDecimal("10.00"))
        );
        return new OrderCreatedEvent(EVENT_ID, T0, ORDER_ID, CUSTOMER_ID, "Alice",
                ORDER_DATE, DELIVERY_DATE, "Casablanca", lines, new BigDecimal("900.00"), "EUR");
    }
}
