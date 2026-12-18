package com.reto.inventory.service;

import com.reto.inventory.dto.StockItem;
import com.reto.inventory.dto.StockRequest;
import com.reto.inventory.exception.BusinessException;
import com.reto.inventory.exception.ErrorCode;
import com.reto.inventory.mapper.ProductMapper;
import com.reto.inventory.model.Product;
import com.reto.inventory.repository.ProductRepository;
import com.reto.inventory.service.impl.InventoryServiceImpl;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InventoryServiceImplTest {

    private final ProductRepository repository = mock(ProductRepository.class);
    private final InventoryServiceImpl service = new InventoryServiceImpl(repository, new ProductMapper());

    @Test
    void availabilityAddsUpRepeatedProducts() {
        when(repository.findById(1L)).thenReturn(Mono.just(product(3)));

        StepVerifier.create(service.checkAvailability(request(new StockItem(1L, 2), new StockItem(1L, 2))))
                .assertNext(response -> {
                    assertFalse(response.available());
                    assertEquals(4, response.items().get(0).requested());
                })
                .verifyComplete();
    }

    @Test
    void reserveDecreasesStock() {
        when(repository.decreaseStock(1L, 2)).thenReturn(Mono.just(1));

        StepVerifier.create(service.reserve(request(new StockItem(1L, 2)))).verifyComplete();
    }

    @Test
    void reserveWithoutStockFails() {
        when(repository.decreaseStock(1L, 2)).thenReturn(Mono.just(0));
        when(repository.findById(1L)).thenReturn(Mono.just(product(1)));

        StepVerifier.create(service.reserve(request(new StockItem(1L, 2))))
                .expectErrorSatisfies(error -> assertEquals(ErrorCode.STOCK_INSUFFICIENT,
                        ((BusinessException) error).getErrorCode()))
                .verify();
    }

    @Test
    void unknownProductIsNotFound() {
        when(repository.findById(9L)).thenReturn(Mono.empty());

        StepVerifier.create(service.findById(9L))
                .expectErrorSatisfies(error -> assertEquals(ErrorCode.PRODUCT_NOT_FOUND,
                        ((BusinessException) error).getErrorCode()))
                .verify();
    }

    private StockRequest request(StockItem... items) {
        return new StockRequest(List.of(items));
    }

    private Product product(int stock) {
        return Product.builder().id(1L).sku("LAP-001").name("Laptop").stock(stock).build();
    }
}
