package com.reto.order.dto;

import com.reto.order.model.OrderStatus;

import java.time.LocalDateTime;

public record StatusHistoryResponse(OrderStatus fromStatus, OrderStatus toStatus, String reason,
                                    String traceId, LocalDateTime changedAt) {
}
