package com.reto.order.controller;

import com.reto.order.dto.CreateOrderRequest;
import com.reto.order.dto.OrderResponse;
import com.reto.order.dto.OrderStatusResponse;
import com.reto.order.dto.StatusHistoryResponse;
import com.reto.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request) {
        return service.create(request);
    }

    @GetMapping
    public Flux<OrderResponse> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Mono<OrderResponse> findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @GetMapping("/{id}/status")
    public Mono<OrderStatusResponse> findStatus(@PathVariable Long id) {
        return service.findStatus(id);
    }

    @GetMapping("/{id}/history")
    public Flux<StatusHistoryResponse> findHistory(@PathVariable Long id) {
        return service.findHistory(id);
    }

    @PatchMapping("/{id}/cancel")
    public Mono<OrderResponse> cancel(@PathVariable Long id) {
        return service.cancel(id);
    }
}
