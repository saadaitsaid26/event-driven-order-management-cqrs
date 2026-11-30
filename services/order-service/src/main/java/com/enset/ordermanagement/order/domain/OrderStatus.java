package com.enset.ordermanagement.order.domain;

/**
 * Order lifecycle statuses from the examination:
 * Créé -> CREATED, Activée -> ACTIVATED, Abandonnée -> ABANDONED,
 * En Préparation -> IN_PREPARATION, Expédiée -> SHIPPED, Livrée -> DELIVERED.
 */
public enum OrderStatus {
    CREATED,
    ACTIVATED,
    ABANDONED,
    IN_PREPARATION,
    SHIPPED,
    DELIVERED
}
