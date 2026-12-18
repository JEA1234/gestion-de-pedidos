package com.reto.order.service.impl;

import com.reto.order.client.InventoryClient;
import com.reto.order.client.dto.AvailabilityResponse;
import com.reto.order.client.dto.StockItem;
import com.reto.order.client.dto.StockRequest;
import com.reto.order.dto.CreateOrderRequest;
import com.reto.order.dto.OrderResponse;
import com.reto.order.dto.OrderStatusResponse;
import com.reto.order.dto.StatusHistoryResponse;
import com.reto.order.exception.BusinessException;
import com.reto.order.exception.ErrorCode;
import com.reto.order.mapper.OrderMapper;
import com.reto.order.model.Order;
import com.reto.order.model.OrderItem;
import com.reto.order.model.OrderStatus;
import com.reto.order.model.OrderStatusHistory;
import com.reto.order.repository.OrderItemRepository;
import com.reto.order.repository.OrderRepository;
import com.reto.order.repository.OrderStatusHistoryRepository;
import com.reto.order.service.OrderService;
import com.reto.order.trace.TraceIdFilter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    /** Errores que hacen que un pedido nuevo termine en FAILED. */
    private static final Set<ErrorCode> FAILING_ERRORS =
            EnumSet.of(ErrorCode.STOCK_INSUFFICIENT, ErrorCode.INVALID_DATA, ErrorCode.SERVICE_UNAVAILABLE);

    private final OrderRepository orderRepository;
    private final OrderItemRepository itemRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final InventoryClient inventoryClient;
    private final OrderMapper mapper;

    // ------------------------------------------------------------------ crear

    /**
     * 1. Registra el pedido en PENDING.
     * 2. Consulta disponibilidad en Inventory.
     * 3. Si hay stock, lo reserva y pasa a CONFIRMED.
     * 4. Si no hay stock, pasa a FAILED y responde STOCK_INSUFFICIENT.
     */
    @Override
    public Mono<OrderResponse> create(CreateOrderRequest request) {
        return currentUser()
                .flatMap(user -> saveNewOrder(user, request))
                .flatMap(order -> processStock(order).then(Mono.defer(() -> findById(order.getId()))));
    }

    private Mono<Order> saveNewOrder(String user, CreateOrderRequest request) {
        LocalDateTime now = LocalDateTime.now();
        Order order = Order.builder()
                .customerId(user)
                .status(OrderStatus.PENDING)
                .createdAt(now)
                .updatedAt(now)
                .build();

        return orderRepository.save(order)
                .flatMap(saved -> {
                    List<OrderItem> items = request.items().stream()
                            .map(i -> OrderItem.builder()
                                    .orderId(saved.getId())
                                    .productId(i.productId())
                                    .quantity(i.quantity())
                                    .build())
                            .toList();
                    return itemRepository.saveAll(items).then()
                            .then(recordHistory(saved.getId(), null, OrderStatus.PENDING, "Pedido registrado"))
                            .thenReturn(saved);
                })
                .doOnNext(saved -> log.info("Pedido {} registrado en PENDING", saved.getId()));
    }

    private Mono<Void> processStock(Order order) {
        Long orderId = order.getId();
        return itemRepository.findByOrderId(orderId).collectList()
                .map(this::toStockRequest)
                .flatMap(stockRequest -> inventoryClient.checkAvailability(stockRequest)
                        .flatMap(availability -> availability.available()
                                ? inventoryClient.reserve(stockRequest)
                                : Mono.<Void>error(new BusinessException(ErrorCode.STOCK_INSUFFICIENT,
                                        describeMissingStock(availability)))))
                .then(Mono.defer(() -> changeStatus(orderId, OrderStatus.PENDING, OrderStatus.CONFIRMED,
                        "Stock validado y reservado")))
                .onErrorResume(BusinessException.class, ex -> FAILING_ERRORS.contains(ex.getErrorCode())
                        ? changeStatus(orderId, OrderStatus.PENDING, OrderStatus.FAILED, ex.getMessage())
                            .then(Mono.<Void>error(new BusinessException(ex.getErrorCode(),
                                    ex.getMessage() + ". El pedido " + orderId + " quedó en estado FAILED")))
                        : Mono.<Void>error(ex));
    }

    // -------------------------------------------------------------- consultas

    @Override
    public Flux<OrderResponse> findAll() {
        return orderRepository.findAll()
                .concatMap(order -> itemRepository.findByOrderId(order.getId()).collectList()
                        .map(items -> mapper.toResponse(order, items)));
    }

    @Override
    public Mono<OrderResponse> findById(Long id) {
        return findOrder(id)
                .flatMap(order -> itemRepository.findByOrderId(id).collectList()
                        .map(items -> mapper.toResponse(order, items)));
    }

    @Override
    public Mono<OrderStatusResponse> findStatus(Long id) {
        return findOrder(id).map(mapper::toStatusResponse);
    }

    @Override
    public Flux<StatusHistoryResponse> findHistory(Long id) {
        return findOrder(id)
                .thenMany(historyRepository.findByOrderIdOrderByIdAsc(id))
                .map(mapper::toHistoryResponse);
    }

    // -------------------------------------------------------------- cancelar

    /**
     * Solo se cancela desde PENDING o CONFIRMED.
     * Si estaba CONFIRMED, se devuelve el stock a Inventory.
     */
    @Override
    public Mono<OrderResponse> cancel(Long id) {
        return findOrder(id)
                .flatMap(order -> {
                    OrderStatus current = order.getStatus();
                    Mono<Void> releaseStock = current == OrderStatus.CONFIRMED
                            ? itemRepository.findByOrderId(id).collectList()
                                .map(this::toStockRequest)
                                .flatMap(inventoryClient::release)
                            : Mono.empty();
                    return changeStatus(id, current, OrderStatus.CANCELLED, "Cancelado por el cliente")
                            .then(releaseStock);
                })
                .then(Mono.defer(() -> findById(id)));
    }

    // ------------------------------------------------------------- auxiliares

    /**
     * Cambio de estado atómico: valida la transición y actualiza solo si el estado
     * en BD sigue siendo el esperado. Si no, responde INVALID_TRANSITION.
     */
    private Mono<Void> changeStatus(Long orderId, OrderStatus from, OrderStatus to, String reason) {
        if (!from.canTransitionTo(to)) {
            return Mono.error(new BusinessException(ErrorCode.INVALID_TRANSITION,
                    "No se puede pasar el pedido " + orderId + " de " + from + " a " + to));
        }
        return orderRepository.updateStatus(orderId, from.name(), to.name(), LocalDateTime.now())
                .flatMap(updated -> updated > 0
                        ? recordHistory(orderId, from, to, reason)
                        : Mono.<Void>error(new BusinessException(ErrorCode.INVALID_TRANSITION,
                                "El pedido " + orderId + " ya no está en estado " + from)))
                .doOnSuccess(v -> log.info("Pedido {}: {} -> {}", orderId, from, to));
    }

    private Mono<Void> recordHistory(Long orderId, OrderStatus from, OrderStatus to, String reason) {
        return Mono.deferContextual(ctx -> {
            String traceId = ctx.getOrDefault(TraceIdFilter.TRACE_KEY, null);
            OrderStatusHistory history = OrderStatusHistory.builder()
                    .orderId(orderId)
                    .fromStatus(from)
                    .toStatus(to)
                    .reason(truncate(reason))
                    .traceId(traceId)
                    .changedAt(LocalDateTime.now())
                    .build();
            return historyRepository.save(history);
        }).then();
    }

    private Mono<Order> findOrder(Long id) {
        return orderRepository.findById(id)
                .switchIfEmpty(Mono.error(new BusinessException(ErrorCode.ORDER_NOT_FOUND,
                        "No existe el pedido con id " + id)));
    }

    /** Usuario autenticado (cuando haya JWT será el usuario de Keycloak). */
    private Mono<String> currentUser() {
        return ReactiveSecurityContextHolder.getContext()
                .map(SecurityContext::getAuthentication)
                .filter(Authentication::isAuthenticated)
                .map(Authentication::getName)
                .defaultIfEmpty("anonymous");
    }

    private StockRequest toStockRequest(List<OrderItem> items) {
        return new StockRequest(items.stream()
                .map(i -> new StockItem(i.getProductId(), i.getQuantity()))
                .toList());
    }

    private String describeMissingStock(AvailabilityResponse availability) {
        return "Stock insuficiente para: " + availability.items().stream()
                .filter(i -> !i.available())
                .map(i -> "producto " + i.productId() + " (pedido " + i.requested()
                        + ", disponible " + i.availableStock() + ")")
                .collect(Collectors.joining(", "));
    }

    private String truncate(String text) {
        return text != null && text.length() > 255 ? text.substring(0, 255) : text;
    }
}
