package com.reto.inventory.dto;

import java.math.BigDecimal;

public record ProductResponse(Long id, String sku, String name, Integer stock, BigDecimal price) {
}
