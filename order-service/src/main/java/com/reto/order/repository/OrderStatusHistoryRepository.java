package com.reto.order.repository;

import com.reto.order.model.OrderStatusHistory;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

public interface OrderStatusHistoryRepository extends ReactiveCrudRepository<OrderStatusHistory, Long> {

    Flux<OrderStatusHistory> findByOrderIdOrderByIdAsc(Long orderId);
}
