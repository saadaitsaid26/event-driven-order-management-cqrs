package com.enset.ordermanagement.inventory.api;

import com.enset.ordermanagement.inventory.domain.ProductStatus;
import jakarta.validation.constraints.NotNull;

public record ChangeProductStatusRequest(@NotNull ProductStatus status) {
}
