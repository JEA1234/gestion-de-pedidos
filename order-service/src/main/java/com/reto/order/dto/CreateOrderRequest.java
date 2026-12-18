package com.reto.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record CreateOrderRequest(
        @NotEmpty(message = "items no puede estar vacío") List<@Valid OrderItemRequest> items) {
}
