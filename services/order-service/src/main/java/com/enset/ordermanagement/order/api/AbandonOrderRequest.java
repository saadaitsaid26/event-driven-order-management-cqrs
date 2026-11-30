package com.enset.ordermanagement.order.api;

import jakarta.validation.constraints.Size;

public record AbandonOrderRequest(@Size(max = 500) String reason) {
}
