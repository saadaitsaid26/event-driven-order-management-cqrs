package com.enset.ordermanagement.inventory.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdjustStockRequest(
        int delta,
        @NotBlank @Size(max = 200) String reason) {
}
