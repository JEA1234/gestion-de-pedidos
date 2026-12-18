package com.reto.inventory.config;

import com.reto.inventory.trace.TraceIdFilter;
import io.micrometer.context.ContextRegistry;
import org.slf4j.MDC;
import org.springframework.context.annotation.Configuration;

/**
 * Copia el traceId del contexto de Reactor al MDC de Logback, aunque la ejecucion
 * cambie de hilo. Requiere spring.reactor.context-propagation=auto.
 */
@Configuration
public class LoggingContextConfig {

    public LoggingContextConfig() {
        ContextRegistry.getInstance().registerThreadLocalAccessor(
                TraceIdFilter.TRACE_KEY,
                () -> MDC.get(TraceIdFilter.TRACE_KEY),
                value -> MDC.put(TraceIdFilter.TRACE_KEY, value),
                () -> MDC.remove(TraceIdFilter.TRACE_KEY));
    }
}
