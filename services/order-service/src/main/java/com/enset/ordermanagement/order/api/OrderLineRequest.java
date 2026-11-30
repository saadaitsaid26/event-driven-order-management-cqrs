package com.enset.ordermanagement.order.api;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

public record OrderLineRequest(
        @NotBlank String productId,
        @Min(1) int quantity,
        @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal discountPercent) {
}
