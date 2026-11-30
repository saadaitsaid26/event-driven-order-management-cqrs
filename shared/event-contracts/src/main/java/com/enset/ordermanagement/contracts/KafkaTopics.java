package com.enset.ordermanagement.contracts;

/**
 * Kafka topic names shared by producers and consumers.
 */
public final class KafkaTopics {

    /** Order lifecycle integration events (key = orderId). */
    public static final String ORDER_EVENTS = "order.events.v1";

    /** Results of the Kafka Streams five-second order aggregation. */
    public static final String ORDER_WINDOWS = "analytics.order-windows.v1";

    private KafkaTopics() {
    }
}
