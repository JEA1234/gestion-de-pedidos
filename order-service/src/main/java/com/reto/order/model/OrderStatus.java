package com.reto.order.model;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Estados del pedido y sus transiciones permitidas (máquina de estados).
 *
 * PENDING   -> CONFIRMED | FAILED | CANCELLED
 * CONFIRMED -> CANCELLED
 * CANCELLED y FAILED son estados finales.
 */
public enum OrderStatus {
    PENDING,
    CONFIRMED,
    CANCELLED,
    FAILED;

    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED = Map.of(
            PENDING, EnumSet.of(CONFIRMED, FAILED, CANCELLED),
            CONFIRMED, EnumSet.of(CANCELLED),
            CANCELLED, EnumSet.noneOf(OrderStatus.class),
            FAILED, EnumSet.noneOf(OrderStatus.class));

    public boolean canTransitionTo(OrderStatus target) {
        return ALLOWED.get(this).contains(target);
    }
}
