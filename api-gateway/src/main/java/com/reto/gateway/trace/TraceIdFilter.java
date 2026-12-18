package com.reto.gateway.trace;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Recibe o genera el X-Trace-Id, lo propaga a los microservicios y lo devuelve en la respuesta.
 * Se ejecuta antes que la seguridad, asi tambien los errores 401/403 llevan traceId.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TraceIdFilter implements WebFilter {

    public static final String TRACE_HEADER = "X-Trace-Id";
    public static final String TRACE_KEY = "traceId";

    private static final Logger log = LoggerFactory.getLogger(TraceIdFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String traceId = exchange.getRequest().getHeaders().getFirst(TRACE_HEADER);
        if (!StringUtils.hasText(traceId)) {
            traceId = UUID.randomUUID().toString();
        }
        final String id = traceId;

        ServerWebExchange mutated = exchange.mutate()
                .request(r -> r.headers(h -> h.set(TRACE_HEADER, id)))
                .build();
        mutated.getAttributes().put(TRACE_KEY, id);
        mutated.getResponse().getHeaders().set(TRACE_HEADER, id);

        logWithTrace(id, "-> {} {}", mutated.getRequest().getMethod(), mutated.getRequest().getURI().getRawPath());

        return chain.filter(mutated)
                .doFinally(signal -> logWithTrace(id, "<- {} {} status={}",
                        mutated.getRequest().getMethod(),
                        mutated.getRequest().getURI().getRawPath(),
                        mutated.getResponse().getStatusCode()));
    }

    private void logWithTrace(String traceId, String format, Object... args) {
        try (MDC.MDCCloseable ignored = MDC.putCloseable(TRACE_KEY, traceId)) {
            log.info(format, args);
        }
    }

    public static String getTraceId(ServerWebExchange exchange) {
        Object value = exchange.getAttribute(TRACE_KEY);
        return value != null ? value.toString() : exchange.getRequest().getHeaders().getFirst(TRACE_HEADER);
    }
}
