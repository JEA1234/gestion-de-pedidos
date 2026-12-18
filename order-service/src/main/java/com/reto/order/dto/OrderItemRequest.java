package com.reto.order.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record OrderItemRequest(
        @NotNull(message = "productId es obligatorio") Long productId,
        @NotNull(message = "quantity es obligatorio")
        @Positive(message = "quantity debe ser mayor a 0") Integer quantity) {
}
