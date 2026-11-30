package com.enset.ordermanagement.order.saga;

import com.enset.ordermanagement.contracts.inventory.ReleaseStockCommand;
import com.enset.ordermanagement.contracts.inventory.ReserveStockCommand;
import com.enset.ordermanagement.contracts.inventory.StockReservationFailedEvent;
import com.enset.ordermanagement.contracts.inventory.StockReservedEvent;
import com.enset.ordermanagement.order.command.AbandonOrderCommand;
import com.enset.ordermanagement.order.command.ConfirmOrderActivationCommand;
import com.enset.ordermanagement.order.domain.OrderLine;
import com.enset.ordermanagement.order.event.OrderActivationRequestedEvent;
import org.axonframework.serialization.SerializedObject;
import org.axonframework.serialization.Serializer;
import org.axonframework.serialization.json.JacksonSerializer;
import org.axonframework.test.matchers.Matchers;
import org.axonframework.test.saga.SagaTestFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

class OrderActivationSagaTest {

    private static final String ORDER_ID = "ord-100";
    private static final Instant T0 = Instant.parse("2026-03-01T10:00:00Z");

    private SagaTestFixture<OrderActivationSaga> fixture;

    @BeforeEach
    void setUp() {
        fixture = new SagaTestFixture<>(OrderActivationSaga.class);
    }

    @Test
    void confirmsOrderActivationWhenAllLinesReserveStock() {
        List<OrderLine> lines = List.of(
                new OrderLine("l1", "p1", "Laptop", 2, new BigDecimal("500.00"), BigDecimal.ZERO),
                new OrderLine("l2", "p2", "Mouse", 3, new BigDecimal("20.00"), BigDecimal.ZERO)
        );

        fixture.givenAggregate(ORDER_ID)
                .published()
                .whenPublishingA(new OrderActivationRequestedEvent(UUID.randomUUID(), T0, ORDER_ID, lines))
                .expectActiveSagas(1)
                .expectDispatchedCommandsMatching(Matchers.listWithAllOf(
                        Matchers.messageWithPayload(Matchers.matches(p -> p instanceof ReserveStockCommand r && r.productId().equals("p1"))),
                        Matchers.messageWithPayload(Matchers.matches(p -> p instanceof ReserveStockCommand r && r.productId().equals("p2")))
                ));

        fixture.givenAPublished(new OrderActivationRequestedEvent(UUID.randomUUID(), T0, ORDER_ID, lines))
                .andThenAPublished(new StockReservedEvent(UUID.randomUUID(), T0.plusSeconds(1), "ord-100:l1", ORDER_ID, "p1", 2, 8))
                .whenPublishingA(new StockReservedEvent(UUID.randomUUID(), T0.plusSeconds(2), "ord-100:l2", ORDER_ID, "p2", 3, 17))
                .expectActiveSagas(0)
                .expectDispatchedCommandsMatching(Matchers.listWithAllOf(
                        Matchers.messageWithPayload(Matchers.matches(p -> p instanceof ConfirmOrderActivationCommand c && c.orderId().equals(ORDER_ID)))
                ));
    }

    @Test
    void compensatesReservedStockAndAbandonsOrderOnReservationFailure() {
        List<OrderLine> lines = List.of(
                new OrderLine("l1", "p1", "Laptop", 2, new BigDecimal("500.00"), BigDecimal.ZERO),
                new OrderLine("l2", "p2", "Mouse", 50, new BigDecimal("20.00"), BigDecimal.ZERO)
        );

        fixture.givenAPublished(new OrderActivationRequestedEvent(UUID.randomUUID(), T0, ORDER_ID, lines))
                .andThenAPublished(new StockReservedEvent(UUID.randomUUID(), T0.plusSeconds(1), "ord-100:l1", ORDER_ID, "p1", 2, 8))
                .whenPublishingA(new StockReservationFailedEvent(UUID.randomUUID(), T0.plusSeconds(2), "ord-100:l2", ORDER_ID, "p2", "Insufficient stock"))
                .expectActiveSagas(0)
                .expectDispatchedCommandsMatching(Matchers.listWithAllOf(
                        Matchers.messageWithPayload(Matchers.matches(p -> p instanceof ReleaseStockCommand rel && rel.reservationId().equals("ord-100:l1"))),
                        Matchers.messageWithPayload(Matchers.matches(p -> p instanceof AbandonOrderCommand ab && ab.compensation() && ab.reason().contains("Insufficient stock")))
                ));
    }

    /**
     * Guards against the production regression where the saga was persisted as an empty
     * JSON object, losing its pending reservation state. The state must survive the exact
     * serializer configured for Axon ({@code axon.serializer.general=jackson}).
     */
    @Test
    void sagaStateSurvivesJacksonSerializationRoundTrip() throws Exception {
        Map<String, OrderActivationSaga.ReservedItem> items = new HashMap<>();
        items.put(ORDER_ID + ":l1", new OrderActivationSaga.ReservedItem("p1", 2));
        items.put(ORDER_ID + ":l2", new OrderActivationSaga.ReservedItem("p2", 3));

        OrderActivationSaga saga = new OrderActivationSaga();
        setField(saga, "orderId", ORDER_ID);
        setField(saga, "itemsByReservation", items);
        setField(saga, "pendingReservationIds", new HashSet<>(items.keySet()));
        setField(saga, "successfulReservationIds", new HashSet<>());

        Serializer serializer = JacksonSerializer.defaultSerializer();
        SerializedObject<byte[]> serialized = serializer.serialize(saga, byte[].class);
        OrderActivationSaga restored = serializer.deserialize(serialized);

        assertNotSame(saga, restored);
        assertEquals(ORDER_ID, getField(restored, "orderId"));
        assertEquals(Set.of(ORDER_ID + ":l1", ORDER_ID + ":l2"), getField(restored, "pendingReservationIds"));
        Map<?, ?> restoredItems = (Map<?, ?>) getField(restored, "itemsByReservation");
        assertEquals(2, restoredItems.size());
        assertEquals(new OrderActivationSaga.ReservedItem("p2", 3), restoredItems.get(ORDER_ID + ":l2"));
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static Object getField(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }
}
