package com.reto.inventory.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record StockItem(
        @NotNull(message = "productId es obligatorio") Long productId,
        @NotNull(message = "quantity es obligatorio")
        @Positive(message = "quantity debe ser mayor a 0") Integer quantity) {
}
