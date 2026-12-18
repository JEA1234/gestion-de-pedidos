package com.reto.order.service;

import com.reto.order.client.InventoryClient;
import com.reto.order.client.dto.AvailabilityResponse;
import com.reto.order.client.dto.ItemAvailability;
import com.reto.order.dto.CreateOrderRequest;
import com.reto.order.dto.OrderItemRequest;
import com.reto.order.exception.BusinessException;
import com.reto.order.exception.ErrorCode;
import com.reto.order.mapper.OrderMapperImpl;
import com.reto.order.model.Order;
import com.reto.order.model.OrderItem;
import com.reto.order.model.OrderStatus;
import com.reto.order.model.OrderStatusHistory;
import com.reto.order.repository.OrderItemRepository;
import com.reto.order.repository.OrderRepository;
import com.reto.order.repository.OrderStatusHistoryRepository;
import com.reto.order.service.impl.OrderServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderServiceImplTest {

    private final OrderRepository orders = mock(OrderRepository.class);
    private final OrderItemRepository items = mock(OrderItemRepository.class);
    private final OrderStatusHistoryRepository history = mock(OrderStatusHistoryRepository.class);
    private final InventoryClient inventory = mock(InventoryClient.class);
    private final OrderServiceImpl service =
            new OrderServiceImpl(orders, items, history, inventory, new OrderMapperImpl());

    private final CreateOrderRequest request = new CreateOrderRequest(List.of(new OrderItemRequest(1L, 2)));

    @BeforeEach
    void setUp() {
        when(orders.save(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setId(10L);
            return Mono.just(order);
        });
        when(orders.updateStatus(any(), any(), any(), any())).thenReturn(Mono.just(1));
        when(items.saveAll(any(Iterable.class))).thenReturn(Flux.empty());
        when(items.findByOrderId(10L)).thenReturn(Flux.just(
                OrderItem.builder().orderId(10L).productId(1L).quantity(2).build()));
        when(history.save(any(OrderStatusHistory.class))).thenAnswer(i -> Mono.just(i.getArgument(0)));
    }

    @Test
    void createWithStockReservesAndConfirms() {
        when(orders.findById(10L)).thenReturn(Mono.just(order(OrderStatus.CONFIRMED)));
        when(inventory.checkAvailability(any())).thenReturn(Mono.just(availability(true)));
        when(inventory.reserve(any())).thenReturn(Mono.empty());

        StepVerifier.create(service.create(request))
                .assertNext(response -> assertEquals(OrderStatus.CONFIRMED, response.status()))
                .verifyComplete();

        verify(inventory).reserve(any());
        verify(orders).updateStatus(eq(10L), eq("PENDING"), eq("CONFIRMED"), any());
    }

    @Test
    void createWithoutStockFailsTheOrder() {
        when(inventory.checkAvailability(any())).thenReturn(Mono.just(availability(false)));

        StepVerifier.create(service.create(request))
                .expectErrorSatisfies(error -> assertCode(ErrorCode.STOCK_INSUFFICIENT, error))
                .verify();

        verify(inventory, never()).reserve(any());
        verify(orders).updateStatus(eq(10L), eq("PENDING"), eq("FAILED"), any());
    }

    @Test
    void cancelConfirmedOrderReleasesStock() {
        when(orders.findById(10L)).thenReturn(
                Mono.just(order(OrderStatus.CONFIRMED)), Mono.just(order(OrderStatus.CANCELLED)));
        when(inventory.release(any())).thenReturn(Mono.empty());

        StepVerifier.create(service.cancel(10L))
                .assertNext(response -> assertEquals(OrderStatus.CANCELLED, response.status()))
                .verifyComplete();

        verify(inventory).release(any());
    }

    @Test
    void cancelTwiceIsAnInvalidTransition() {
        when(orders.findById(10L)).thenReturn(Mono.just(order(OrderStatus.CANCELLED)));

        StepVerifier.create(service.cancel(10L))
                .expectErrorSatisfies(error -> assertCode(ErrorCode.INVALID_TRANSITION, error))
                .verify();

        verify(inventory, never()).release(any());
    }

    @Test
    void unknownOrderIsNotFound() {
        when(orders.findById(99L)).thenReturn(Mono.empty());

        StepVerifier.create(service.findById(99L))
                .expectErrorSatisfies(error -> assertCode(ErrorCode.ORDER_NOT_FOUND, error))
                .verify();
    }

    private Order order(OrderStatus status) {
        return Order.builder().id(10L).customerId("tester").status(status).build();
    }

    private AvailabilityResponse availability(boolean available) {
        return new AvailabilityResponse(available,
                List.of(new ItemAvailability(1L, 2, available ? 5 : 0, available)));
    }

    private void assertCode(ErrorCode expected, Throwable error) {
        assertEquals(expected, ((BusinessException) error).getErrorCode());
    }
}
