package com.reto.order.repository;

import com.reto.order.model.Order;
import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;

public interface OrderRepository extends ReactiveCrudRepository<Order, Long> {

    /**
     * Cambia el estado solo si el pedido sigue en el estado esperado.
     * Evita cancelaciones duplicadas aunque lleguen dos peticiones al mismo tiempo.
     */
    @Modifying
    @Query("UPDATE orders SET status = :newStatus, updated_at = :updatedAt "
            + "WHERE id = :id AND status = :currentStatus")
    Mono<Integer> updateStatus(@Param("id") Long id,
                               @Param("currentStatus") String currentStatus,
                               @Param("newStatus") String newStatus,
                               @Param("updatedAt") LocalDateTime updatedAt);
}
