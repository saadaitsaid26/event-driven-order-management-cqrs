package com.enset.ordermanagement.order.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record CreateOrderRequest(
        @NotBlank String customerId,
        LocalDate orderDate,
        LocalDate deliveryDate,
        @NotBlank @Size(max = 255) String deliveryAddress,
        @NotEmpty List<@Valid OrderLineRequest> lines) {
}
