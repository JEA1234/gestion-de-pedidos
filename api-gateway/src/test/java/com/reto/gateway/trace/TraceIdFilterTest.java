package com.reto.gateway.trace;

import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class TraceIdFilterTest {

    private final TraceIdFilter filter = new TraceIdFilter();

    @Test
    void propagatesTheReceivedTraceId() {
        ServerWebExchange forwarded = run(MockServerHttpRequest.get("/api/orders")
                .header(TraceIdFilter.TRACE_HEADER, "abc-123").build());

        assertEquals("abc-123", forwarded.getRequest().getHeaders().getFirst(TraceIdFilter.TRACE_HEADER));
        assertEquals("abc-123", forwarded.getResponse().getHeaders().getFirst(TraceIdFilter.TRACE_HEADER));
    }

    @Test
    void generatesATraceIdWhenMissing() {
        ServerWebExchange forwarded = run(MockServerHttpRequest.get("/api/orders").build());

        assertNotNull(forwarded.getRequest().getHeaders().getFirst(TraceIdFilter.TRACE_HEADER));
    }

    private ServerWebExchange run(MockServerHttpRequest request) {
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        StepVerifier.create(filter.filter(MockServerWebExchange.from(request), exchange -> {
            forwarded.set(exchange);
            return Mono.empty();
        })).verifyComplete();
        return forwarded.get();
    }
}
