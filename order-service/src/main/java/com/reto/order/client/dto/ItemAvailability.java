package com.reto.order.client.dto;

public record ItemAvailability(Long productId, Integer requested, Integer availableStock, boolean available) {
}
