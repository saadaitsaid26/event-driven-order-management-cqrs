package com.enset.ordermanagement.inventory.domain;

/**
 * Product lifecycle states specified in the examination:
 * Disponible -> AVAILABLE, Rupture -> OUT_OF_STOCK,
 * Production -> IN_PRODUCTION, Abandon -> DISCONTINUED.
 */
public enum ProductStatus {
    AVAILABLE,
    OUT_OF_STOCK,
    IN_PRODUCTION,
    DISCONTINUED
}
