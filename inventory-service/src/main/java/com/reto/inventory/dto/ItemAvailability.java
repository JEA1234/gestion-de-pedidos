package com.reto.inventory.dto;

public record ItemAvailability(Long productId, Integer requested, Integer availableStock, boolean available) {
}
