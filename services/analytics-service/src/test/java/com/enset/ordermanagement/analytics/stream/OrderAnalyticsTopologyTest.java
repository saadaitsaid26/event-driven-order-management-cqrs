package com.enset.ordermanagement.analytics.stream;

import com.enset.ordermanagement.contracts.KafkaTopics;
import com.enset.ordermanagement.contracts.OrderEventTypes;
import com.enset.ordermanagement.contracts.OrderIntegrationEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.StreamsConfig;
import org.apache.kafka.streams.TestInputTopic;
import org.apache.kafka.streams.TestOutputTopic;
import org.apache.kafka.streams.TopologyTestDriver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.kafka.support.serializer.JsonSerde;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OrderAnalyticsTopologyTest {

    private static final Instant T0 = Instant.parse("2026-03-01T10:00:00Z");

    private TopologyTestDriver testDriver;
    private TestInputTopic<String, OrderIntegrationEvent> inputTopic;
    private TestOutputTopic<String, WindowResult> outputTopic;

    @TempDir
    Path stateDir;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        StreamsBuilder builder = new StreamsBuilder();
        OrderAnalyticsTopology.buildTopology(builder, objectMapper);

        Properties props = new Properties();
        props.put(StreamsConfig.APPLICATION_ID_CONFIG, "analytics-topology-test");
        props.put(StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "dummy:9092");
        props.put(StreamsConfig.STATE_DIR_CONFIG, stateDir.toAbsolutePath().toString());
        props.put(StreamsConfig.STATESTORE_CACHE_MAX_BYTES_CONFIG, 0);

        testDriver = new TopologyTestDriver(builder.build(), props);

        JsonSerde<OrderIntegrationEvent> eventSerde = new JsonSerde<>(OrderIntegrationEvent.class, objectMapper);
        eventSerde.noTypeInfo();
        JsonSerde<WindowResult> resultSerde = new JsonSerde<>(WindowResult.class, objectMapper);
        resultSerde.noTypeInfo();
        resultSerde.deserializer().addTrustedPackages("com.enset.ordermanagement.*");

        inputTopic = testDriver.createInputTopic(
                KafkaTopics.ORDER_EVENTS,
                Serdes.String().serializer(),
                eventSerde.serializer());

        outputTopic = testDriver.createOutputTopic(
                KafkaTopics.ORDER_WINDOWS,
                Serdes.String().deserializer(),
                resultSerde.deserializer());
    }

    @AfterEach
    void tearDown() {
        if (testDriver != null) {
            testDriver.close();
        }
    }

    @Test
    void aggregatesSingleAndMultipleOrdersInFiveSecondWindow() {
        inputTopic.pipeInput("ord-1", orderEvent("ord-1", OrderEventTypes.ORDER_CREATED, T0.plusSeconds(1), "120.50"));
        inputTopic.pipeInput("ord-2", orderEvent("ord-2", OrderEventTypes.ORDER_CREATED, T0.plusSeconds(3), "79.55"));

        List<WindowResult> results = outputTopic.readValuesToList();
        assertThat(results).hasSize(2);

        WindowResult first = results.get(0);
        assertThat(first.windowStart()).isEqualTo(T0);
        assertThat(first.windowEnd()).isEqualTo(T0.plusSeconds(5));
        assertThat(first.orderCount()).isEqualTo(1L);
        assertThat(first.totalAmount()).isEqualByComparingTo("120.50");
        assertThat(first.currency()).isEqualTo("EUR");

        WindowResult second = results.get(1);
        assertThat(second.windowStart()).isEqualTo(T0);
        assertThat(second.windowEnd()).isEqualTo(T0.plusSeconds(5));
        assertThat(second.orderCount()).isEqualTo(2L);
        assertThat(second.totalAmount()).isEqualByComparingTo("200.05");
    }

    @Test
    void separatesFiveSecondTumblingWindowBoundariesAndIgnoresNonCreatedEvents() {
        inputTopic.pipeInput("ord-1", orderEvent("ord-1", OrderEventTypes.ORDER_CREATED, T0.plusMillis(4999), "50.00"));
        inputTopic.pipeInput("ord-1", orderEvent("ord-1", OrderEventTypes.ORDER_ACTIVATED, T0.plusMillis(4999), "50.00"));
        inputTopic.pipeInput("ord-2", orderEvent("ord-2", OrderEventTypes.ORDER_CREATED, T0.plusSeconds(5), "75.00"));

        List<WindowResult> results = outputTopic.readValuesToList();
        assertThat(results).hasSize(2);
        assertThat(results.get(0).windowStart()).isEqualTo(T0);
        assertThat(results.get(0).orderCount()).isEqualTo(1L);
        assertThat(results.get(0).totalAmount()).isEqualByComparingTo("50.00");

        assertThat(results.get(1).windowStart()).isEqualTo(T0.plusSeconds(5));
        assertThat(results.get(1).windowEnd()).isEqualTo(T0.plusSeconds(10));
        assertThat(results.get(1).orderCount()).isEqualTo(1L);
        assertThat(results.get(1).totalAmount()).isEqualByComparingTo("75.00");
    }

    @Test
    void deduplicatesRepeatedOrderCreatedEvents() {
        OrderIntegrationEvent original = orderEvent("ord-dup", OrderEventTypes.ORDER_CREATED, T0.plusSeconds(1), "99.99");
        OrderIntegrationEvent duplicate = orderEvent("ord-dup", OrderEventTypes.ORDER_CREATED, T0.plusSeconds(2), "99.99");

        inputTopic.pipeInput("ord-dup", original);
        inputTopic.pipeInput("ord-dup", duplicate);

        List<WindowResult> results = outputTopic.readValuesToList();
        assertThat(results).hasSize(1);
        assertThat(results.getFirst().orderCount()).isEqualTo(1L);
        assertThat(results.getFirst().totalAmount()).isEqualByComparingTo("99.99");
    }

    @Test
    void acceptsOutOfOrderEventWithinGracePeriodAndDropsPastGrace() {
        // Window 1: [T0, T0+5s), grace = 2s -> closes after stream time > T0+7s
        inputTopic.pipeInput("ord-1", orderEvent("ord-1", OrderEventTypes.ORDER_CREATED, T0.plusSeconds(6), "100.00"));
        // Out-of-order for Window 1 while stream time is T0+6s (within 2s grace of T0+5s)
        inputTopic.pipeInput("ord-2", orderEvent("ord-2", OrderEventTypes.ORDER_CREATED, T0.plusSeconds(2), "40.00"));
        // Advance stream time to T0+8s (past grace period of Window 1)
        inputTopic.pipeInput("ord-3", orderEvent("ord-3", OrderEventTypes.ORDER_CREATED, T0.plusSeconds(8), "30.00"));
        // Very late event for Window 1 -> dropped by windowing
        inputTopic.pipeInput("ord-4", orderEvent("ord-4", OrderEventTypes.ORDER_CREATED, T0.plusSeconds(3), "25.00"));

        List<WindowResult> results = outputTopic.readValuesToList();
        assertThat(results).hasSize(3);
        assertThat(results.get(1).windowStart()).isEqualTo(T0);
        assertThat(results.get(1).orderCount()).isEqualTo(1L);
        assertThat(results.get(1).totalAmount()).isEqualByComparingTo("40.00");

        assertThat(results.get(2).windowStart()).isEqualTo(T0.plusSeconds(5));
        assertThat(results.get(2).orderCount()).isEqualTo(2L);
        assertThat(results.get(2).totalAmount()).isEqualByComparingTo("130.00");
    }

    private OrderIntegrationEvent orderEvent(String orderId, String eventType, Instant occurredAt, String amount) {
        return new OrderIntegrationEvent(
                UUID.randomUUID(),
                eventType,
                OrderIntegrationEvent.CURRENT_SCHEMA_VERSION,
                orderId,
                occurredAt,
                "cust-1",
                "CREATED",
                new BigDecimal(amount),
                "EUR",
                List.of(),
                null);
    }
}
