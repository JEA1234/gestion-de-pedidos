package com.reto.inventory.service.impl;

import com.reto.inventory.dto.AvailabilityResponse;
import com.reto.inventory.dto.ItemAvailability;
import com.reto.inventory.dto.ProductResponse;
import com.reto.inventory.dto.StockItem;
import com.reto.inventory.dto.StockRequest;
import com.reto.inventory.exception.BusinessException;
import com.reto.inventory.exception.ErrorCode;
import com.reto.inventory.mapper.ProductMapper;
import com.reto.inventory.model.Product;
import com.reto.inventory.repository.ProductRepository;
import com.reto.inventory.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {

    private final ProductRepository repository;
    private final ProductMapper mapper;

    @Override
    public Flux<ProductResponse> findAll() {
        return repository.findAll().map(mapper::toResponse);
    }

    @Override
    public Mono<ProductResponse> findById(Long id) {
        return findProduct(id).map(mapper::toResponse);
    }

    @Override
    public Mono<AvailabilityResponse> checkAvailability(StockRequest request) {
        return Flux.fromIterable(groupByProduct(request).entrySet())
                .concatMap(entry -> findProduct(entry.getKey())
                        .map(p -> new ItemAvailability(
                                p.getId(), entry.getValue(), p.getStock(), p.getStock() >= entry.getValue())))
                .collectList()
                .map(items -> new AvailabilityResponse(
                        items.stream().allMatch(ItemAvailability::available), items));
    }

    /**
     * Descuenta el stock de todos los productos dentro de una transacción:
     * si uno falla, se revierte todo.
     */
    @Override
    @Transactional
    public Mono<Void> reserve(StockRequest request) {
        return Flux.fromIterable(groupByProduct(request).entrySet())
                .concatMap(entry -> repository.decreaseStock(entry.getKey(), entry.getValue())
                        .flatMap(updated -> updated > 0
                                ? Mono.<Void>empty()
                                : explainReserveFailure(entry.getKey())))
                .then()
                .doOnSuccess(v -> log.info("Stock reservado para {} producto(s)", request.items().size()));
    }

    /** Devuelve el stock de un pedido cancelado. */
    @Override
    @Transactional
    public Mono<Void> release(StockRequest request) {
        return Flux.fromIterable(groupByProduct(request).entrySet())
                .concatMap(entry -> repository.increaseStock(entry.getKey(), entry.getValue())
                        .flatMap(updated -> updated > 0
                                ? Mono.<Void>empty()
                                : Mono.<Void>error(new BusinessException(ErrorCode.PRODUCT_NOT_FOUND,
                                        "No existe el producto con id " + entry.getKey()))))
                .then()
                .doOnSuccess(v -> log.info("Stock devuelto para {} producto(s)", request.items().size()));
    }

    /** Si no se actualizó ninguna fila, averigua si el producto no existe o si no alcanzó el stock. */
    private Mono<Void> explainReserveFailure(Long productId) {
        return findProduct(productId)
                .flatMap(p -> Mono.error(new BusinessException(ErrorCode.STOCK_INSUFFICIENT,
                        "Stock insuficiente para el producto " + productId + " (disponible: " + p.getStock() + ")")));
    }

    private Mono<Product> findProduct(Long id) {
        return repository.findById(id)
                .switchIfEmpty(Mono.error(new BusinessException(ErrorCode.PRODUCT_NOT_FOUND,
                        "No existe el producto con id " + id)));
    }

    /** Si el mismo producto viene dos veces en el pedido, suma sus cantidades. */
    private Map<Long, Integer> groupByProduct(StockRequest request) {
        return request.items().stream()
                .collect(Collectors.groupingBy(StockItem::productId, LinkedHashMap::new,
                        Collectors.summingInt(StockItem::quantity)));
    }
}
