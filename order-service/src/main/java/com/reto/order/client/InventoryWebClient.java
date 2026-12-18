package com.reto.order.client;

import com.reto.order.client.dto.AvailabilityResponse;
import com.reto.order.client.dto.RemoteError;
import com.reto.order.client.dto.StockRequest;
import com.reto.order.exception.BusinessException;
import com.reto.order.exception.ErrorCode;
import com.reto.order.trace.TraceIdFilter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import reactor.core.publisher.Mono;

/**
 * Implementación HTTP reactiva con WebClient.
 * Propaga el X-Trace-Id y traduce los errores de Inventory a errores de negocio.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryWebClient implements InventoryClient {

    private final WebClient inventoryWebClient;

    @Override
    public Mono<AvailabilityResponse> checkAvailability(StockRequest request) {
        return post("/api/inventory/availability", request)
                .flatMap(spec -> spec.retrieve()
                        .onStatus(HttpStatusCode::isError, this::toBusinessException)
                        .bodyToMono(AvailabilityResponse.class))
                .onErrorMap(WebClientRequestException.class, this::unavailable);
    }

    @Override
    public Mono<Void> reserve(StockRequest request) {
        return send("/api/inventory/reserve", request);
    }

    @Override
    public Mono<Void> release(StockRequest request) {
        return send("/api/inventory/release", request);
    }

    private Mono<Void> send(String uri, StockRequest request) {
        return post(uri, request)
                .flatMap(spec -> spec.retrieve()
                        .onStatus(HttpStatusCode::isError, this::toBusinessException)
                        .toBodilessEntity())
                .then()
                .onErrorMap(WebClientRequestException.class, this::unavailable);
    }

    /** Arma la petición agregando el X-Trace-Id que viene en el contexto de Reactor. */
    private Mono<WebClient.RequestHeadersSpec<?>> post(String uri, StockRequest request) {
        return Mono.deferContextual(ctx -> {
            String traceId = ctx.getOrDefault(TraceIdFilter.TRACE_KEY, "");
            log.info("Llamando a Inventory {} [traceId={}]", uri, traceId);
            return Mono.just(inventoryWebClient.post()
                    .uri(uri)
                    .header(TraceIdFilter.TRACE_HEADER, traceId)
                    .bodyValue(request));
        });
    }

    private Mono<? extends Throwable> toBusinessException(ClientResponse response) {
        int status = response.statusCode().value();
        return response.bodyToMono(RemoteError.class)
                .defaultIfEmpty(new RemoteError(null, "Error en Inventory Service"))
                .map(error -> switch (status) {
                    case 409 -> new BusinessException(ErrorCode.STOCK_INSUFFICIENT, error.message());
                    case 400, 404 -> new BusinessException(ErrorCode.INVALID_DATA, error.message());
                    default -> new BusinessException(ErrorCode.SERVICE_UNAVAILABLE,
                            "Error en Inventory Service: " + error.message());
                });
    }

    private Throwable unavailable(WebClientRequestException ex) {
        log.error("Inventory Service no responde: {}", ex.getMessage());
        return new BusinessException(ErrorCode.SERVICE_UNAVAILABLE, "Inventory Service no está disponible");
    }
}
