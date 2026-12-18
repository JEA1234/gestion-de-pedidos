package com.reto.order.service;

import com.reto.order.dto.CreateOrderRequest;
import com.reto.order.dto.OrderResponse;
import com.reto.order.dto.OrderStatusResponse;
import com.reto.order.dto.StatusHistoryResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface OrderService {

    Mono<OrderResponse> create(CreateOrderRequest request);

    Flux<OrderResponse> findAll();

    Mono<OrderResponse> findById(Long id);

    Mono<OrderStatusResponse> findStatus(Long id);

    Flux<StatusHistoryResponse> findHistory(Long id);

    Mono<OrderResponse> cancel(Long id);
}
