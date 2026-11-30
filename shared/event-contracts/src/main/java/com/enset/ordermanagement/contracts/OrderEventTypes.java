package com.enset.ordermanagement.contracts;

/**
 * Wire names of the versioned order integration events published to Kafka.
 * Never rename an existing value: add a new version instead.
 */
public final class OrderEventTypes {

    public static final String ORDER_CREATED = "order.created.v1";
    public static final String ORDER_ACTIVATED = "order.activated.v1";
    public static final String ORDER_ABANDONED = "order.abandoned.v1";
    public static final String ORDER_IN_PREPARATION = "order.in-preparation.v1";
    public static final String ORDER_SHIPPED = "order.shipped.v1";
    public static final String ORDER_DELIVERED = "order.delivered.v1";

    private OrderEventTypes() {
    }
}
