package com.reto.order.client;

import com.reto.order.client.dto.AvailabilityResponse;
import com.reto.order.client.dto.StockRequest;
import reactor.core.publisher.Mono;

/** Puerto de salida hacia Inventory Service (el servicio de pedidos no sabe que es HTTP). */
public interface InventoryClient {

    Mono<AvailabilityResponse> checkAvailability(StockRequest request);

    Mono<Void> reserve(StockRequest request);

    Mono<Void> release(StockRequest request);
}
