package com.reto.inventory.service;

import com.reto.inventory.dto.AvailabilityResponse;
import com.reto.inventory.dto.ProductResponse;
import com.reto.inventory.dto.StockRequest;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Contrato del servicio (SOLID: el controller depende de la interfaz, no de la implementación). */
public interface InventoryService {

    Flux<ProductResponse> findAll();

    Mono<ProductResponse> findById(Long id);

    Mono<AvailabilityResponse> checkAvailability(StockRequest request);

    Mono<Void> reserve(StockRequest request);

    Mono<Void> release(StockRequest request);
}
