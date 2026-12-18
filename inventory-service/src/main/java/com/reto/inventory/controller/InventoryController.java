package com.reto.inventory.controller;

import com.reto.inventory.dto.AvailabilityResponse;
import com.reto.inventory.dto.ProductResponse;
import com.reto.inventory.dto.StockRequest;
import com.reto.inventory.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService service;

    @GetMapping("/products")
    public Flux<ProductResponse> findAll() {
        return service.findAll();
    }

    @GetMapping("/products/{id}")
    public Mono<ProductResponse> findById(@PathVariable Long id) {
        return service.findById(id);
    }

    /** Uso interno: Order Service pregunta si hay stock. */
    @PostMapping("/availability")
    public Mono<AvailabilityResponse> checkAvailability(@Valid @RequestBody StockRequest request) {
        return service.checkAvailability(request);
    }

    /** Uso interno: Order Service descuenta el stock al confirmar un pedido. */
    @PostMapping("/reserve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> reserve(@Valid @RequestBody StockRequest request) {
        return service.reserve(request);
    }

    /** Uso interno: Order Service devuelve el stock al cancelar un pedido confirmado. */
    @PostMapping("/release")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> release(@Valid @RequestBody StockRequest request) {
        return service.release(request);
    }
}
