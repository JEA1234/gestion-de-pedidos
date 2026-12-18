package com.reto.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Solo enruta: el Gateway no tiene reglas de negocio ni compone respuestas.
 * Los endpoints internos de inventario (/availability, /reserve, /release)
 * NO se exponen: solo los usa Order Service dentro de la red Docker.
 */
@Configuration
public class RoutesConfig {

    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder,
                               @Value("${routes.order-service-url}") String orderUrl,
                               @Value("${routes.inventory-service-url}") String inventoryUrl) {
        return builder.routes()
                .route("docs-orders", r -> r.path("/docs/orders")
                        .filters(f -> f.setPath("/v3/api-docs").dedupeResponseHeader("X-Trace-Id", "RETAIN_FIRST")).uri(orderUrl))
                .route("docs-inventory", r -> r.path("/docs/inventory")
                        .filters(f -> f.setPath("/v3/api-docs").dedupeResponseHeader("X-Trace-Id", "RETAIN_FIRST")).uri(inventoryUrl))
                .route("order-service", r -> r.path("/api/orders/**")
                        .filters(f -> f.dedupeResponseHeader("X-Trace-Id", "RETAIN_FIRST")).uri(orderUrl))
                .route("inventory-products", r -> r.path("/api/inventory/products/**")
                        .filters(f -> f.dedupeResponseHeader("X-Trace-Id", "RETAIN_FIRST")).uri(inventoryUrl))
                .build();
    }
}
