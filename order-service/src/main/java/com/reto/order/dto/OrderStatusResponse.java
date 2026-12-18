package com.reto.order.dto;

import com.reto.order.model.OrderStatus;

import java.time.LocalDateTime;

public record OrderStatusResponse(Long id, OrderStatus status, LocalDateTime updatedAt) {
}
