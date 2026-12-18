package com.reto.inventory.aop;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Logging transversal de la capa de servicio: inicio, fin, duracion y error.
 * Es reactivo: mide cuando el Mono/Flux se ejecuta, no cuando se construye.
 */
@Slf4j
@Aspect
@Component
public class LoggingAspect {

    @Around("execution(* com.reto.inventory.service.impl.*.*(..))")
    public Object logService(ProceedingJoinPoint joinPoint) throws Throwable {
        String method = joinPoint.getSignature().toShortString();
        Object result = joinPoint.proceed();

        if (result instanceof Mono<?> mono) {
            return Mono.defer(() -> {
                long start = System.nanoTime();
                log.info("Inicio {}", method);
                return mono
                        .doOnSuccess(value -> logEnd(method, start))
                        .doOnError(error -> logError(method, start, error));
            });
        }
        if (result instanceof Flux<?> flux) {
            return Flux.defer(() -> {
                long start = System.nanoTime();
                log.info("Inicio {}", method);
                return flux
                        .doOnComplete(() -> logEnd(method, start))
                        .doOnError(error -> logError(method, start, error));
            });
        }
        return result;
    }

    private void logEnd(String method, long start) {
        log.info("Fin {} ({} ms)", method, elapsedMillis(start));
    }

    private void logError(String method, long start, Throwable error) {
        log.warn("Error en {} ({} ms): {}", method, elapsedMillis(start), error.getMessage());
    }

    private long elapsedMillis(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }
}
