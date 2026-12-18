package com.reto.inventory.repository;

import com.reto.inventory.model.Product;
import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Mono;

public interface ProductRepository extends ReactiveCrudRepository<Product, Long> {

    /**
     * Descuenta stock de forma atómica: solo actualiza si alcanza el stock.
     * Devuelve la cantidad de filas actualizadas (1 = ok, 0 = no alcanzó o no existe).
     */
    @Modifying
    @Query("UPDATE products SET stock = stock - :quantity WHERE id = :id AND stock >= :quantity")
    Mono<Integer> decreaseStock(@Param("id") Long id, @Param("quantity") Integer quantity);

    /** Devuelve stock (por ejemplo, cuando se cancela un pedido confirmado). */
    @Modifying
    @Query("UPDATE products SET stock = stock + :quantity WHERE id = :id")
    Mono<Integer> increaseStock(@Param("id") Long id, @Param("quantity") Integer quantity);
}
