package com.enset.ordermanagement.inventory.api;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record UpdateProductRequest(
        @NotBlank String categoryId,
        @NotBlank @Size(max = 160) String name,
        @NotNull @DecimalMin("0.01") BigDecimal price) {
}
