package com.enset.ordermanagement.analytics.stream;

import com.enset.ordermanagement.contracts.KafkaTopics;
import com.enset.ordermanagement.contracts.OrderIntegrationEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.Consumed;
import org.apache.kafka.streams.kstream.Grouped;
import org.apache.kafka.streams.kstream.KStream;
import org.apache.kafka.streams.kstream.Materialized;
import org.apache.kafka.streams.kstream.Produced;
import org.apache.kafka.streams.kstream.TimeWindows;
import org.apache.kafka.streams.state.Stores;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafkaStreams;
import org.springframework.kafka.support.serializer.JsonSerde;

import java.time.Duration;

/**
 * Kafka Streams topology computing order count and monetary total over
 * five-second tumbling windows with a two-second grace period.
 */
@Configuration
@EnableKafkaStreams
@ConditionalOnProperty(name = "spring.kafka.streams.auto-startup", havingValue = "true", matchIfMissing = true)
public class OrderAnalyticsTopology {

    public static final Duration WINDOW_SIZE = Duration.ofSeconds(5);
    public static final Duration GRACE_PERIOD = Duration.ofSeconds(2);

    @Bean
    public KStream<String, WindowResult> orderAnalyticsStream(StreamsBuilder builder, ObjectMapper objectMapper) {
        return buildTopology(builder, objectMapper);
    }

    public static KStream<String, WindowResult> buildTopology(StreamsBuilder builder, ObjectMapper objectMapper) {
        JsonSerde<OrderIntegrationEvent> eventSerde = jsonSerde(OrderIntegrationEvent.class, objectMapper);
        JsonSerde<WindowAggregate> aggregateSerde = jsonSerde(WindowAggregate.class, objectMapper);
        JsonSerde<WindowResult> resultSerde = jsonSerde(WindowResult.class, objectMapper);

        builder.addStateStore(
                Stores.keyValueStoreBuilder(
                        Stores.persistentKeyValueStore(OrderDeduplicationProcessor.STORE_NAME),
                        Serdes.String(),
                        Serdes.Long()));

        KStream<String, WindowResult> windows = builder
                .stream(KafkaTopics.ORDER_EVENTS,
                        Consumed.with(Serdes.String(), eventSerde)
                                .withTimestampExtractor(new OrderEventTimestampExtractor()))
                .filter((key, event) -> event != null
                        && event.isOrderCreated()
                        && event.aggregateId() != null
                        && event.occurredAt() != null
                        && event.totalAmount() != null)
                .process(OrderDeduplicationProcessor::new, OrderDeduplicationProcessor.STORE_NAME)
                .groupBy((key, event) -> "ALL_ORDERS", Grouped.with(Serdes.String(), eventSerde))
                .windowedBy(TimeWindows.ofSizeAndGrace(WINDOW_SIZE, GRACE_PERIOD))
                .aggregate(
                        WindowAggregate::empty,
                        (key, event, aggregate) -> aggregate.add(event),
                        Materialized.with(Serdes.String(), aggregateSerde))
                .toStream()
                .map((windowedKey, aggregate) -> KeyValue.pair(
                        windowedKey.window().startTime().toString(),
                        new WindowResult(
                                windowedKey.window().startTime(),
                                windowedKey.window().endTime(),
                                aggregate.orderCount(),
                                aggregate.totalAmount(),
                                aggregate.currency())));

        windows.to(KafkaTopics.ORDER_WINDOWS, Produced.with(Serdes.String(), resultSerde));
        return windows;
    }

    private static <T> JsonSerde<T> jsonSerde(Class<T> targetType, ObjectMapper objectMapper) {
        JsonSerde<T> serde = new JsonSerde<>(targetType, objectMapper);
        serde.noTypeInfo();
        serde.deserializer().addTrustedPackages("com.enset.ordermanagement.*");
        return serde;
    }
}
