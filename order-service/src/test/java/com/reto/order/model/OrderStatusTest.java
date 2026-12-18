package com.reto.order.model;

import org.junit.jupiter.api.Test;

import static com.reto.order.model.OrderStatus.CANCELLED;
import static com.reto.order.model.OrderStatus.CONFIRMED;
import static com.reto.order.model.OrderStatus.FAILED;
import static com.reto.order.model.OrderStatus.PENDING;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderStatusTest {

    @Test
    void allowsValidTransitions() {
        assertTrue(PENDING.canTransitionTo(CONFIRMED));
        assertTrue(PENDING.canTransitionTo(FAILED));
        assertTrue(PENDING.canTransitionTo(CANCELLED));
        assertTrue(CONFIRMED.canTransitionTo(CANCELLED));
    }

    @Test
    void rejectsInvalidAndDuplicatedTransitions() {
        assertFalse(CANCELLED.canTransitionTo(CANCELLED));
        assertFalse(CANCELLED.canTransitionTo(CONFIRMED));
        assertFalse(FAILED.canTransitionTo(CANCELLED));
        assertFalse(CONFIRMED.canTransitionTo(PENDING));
    }
}
