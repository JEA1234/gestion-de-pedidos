package com.reto.order.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import reactor.core.publisher.Hooks;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;

class LoggingContextConfigTest {

    @AfterEach
    void tearDown() {
        Hooks.disableAutomaticContextPropagation();
    }

    @Test
    void traceIdReachesTheMdcOnAnotherThread() {
        new LoggingContextConfig();
        Hooks.enableAutomaticContextPropagation();

        Mono<String> traceInMdc = Mono.just("x")
                .publishOn(Schedulers.parallel())
                .map(ignored -> String.valueOf(MDC.get("traceId")))
                .contextWrite(ctx -> ctx.put("traceId", "abc-123"));

        StepVerifier.create(traceInMdc).expectNext("abc-123").verifyComplete();
    }
}
