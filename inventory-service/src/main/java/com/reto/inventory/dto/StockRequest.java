package com.reto.inventory.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/** Se usa tanto para consultar disponibilidad como para reservar stock. */
public record StockRequest(
        @NotEmpty(message = "items no puede estar vacío") List<@Valid StockItem> items) {
}
