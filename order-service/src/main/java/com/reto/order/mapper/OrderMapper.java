package com.reto.order.mapper;

import com.reto.order.dto.OrderItemResponse;
import com.reto.order.dto.OrderResponse;
import com.reto.order.dto.OrderStatusResponse;
import com.reto.order.dto.StatusHistoryResponse;
import com.reto.order.model.Order;
import com.reto.order.model.OrderItem;
import com.reto.order.model.OrderStatusHistory;
import org.mapstruct.Mapper;

import java.util.List;

/** MapStruct genera la implementación en tiempo de compilación. */
@Mapper(componentModel = "spring")
public interface OrderMapper {

    OrderItemResponse toItemResponse(OrderItem item);

    List<OrderItemResponse> toItemResponses(List<OrderItem> items);

    StatusHistoryResponse toHistoryResponse(OrderStatusHistory history);

    OrderStatusResponse toStatusResponse(Order order);

    default OrderResponse toResponse(Order order, List<OrderItem> items) {
        return new OrderResponse(order.getId(), order.getCustomerId(), order.getStatus(),
                toItemResponses(items), order.getCreatedAt(), order.getUpdatedAt());
    }
}
