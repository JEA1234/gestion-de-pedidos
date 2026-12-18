package com.reto.order.dto;

import com.reto.order.model.OrderStatus;

import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(Long id, String customerId, OrderStatus status, List<OrderItemResponse> items,
                            LocalDateTime createdAt, LocalDateTime updatedAt) {
}
