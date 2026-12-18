package com.reto.gateway.error;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebExceptionHandler;
import reactor.core.publisher.Mono;

import java.net.ConnectException;
import java.net.UnknownHostException;

import com.reto.gateway.trace.TraceIdFilter;

/** Convierte los errores propios del Gateway (ruta inexistente, servicio caido, timeout...) al formato del reto. */
@Component
@Order(-2) // antes del handler por defecto de Spring Boot (-1)
public class GatewayExceptionHandler implements WebExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GatewayExceptionHandler.class);

    private final ErrorWriter writer;

    public GatewayExceptionHandler(ErrorWriter writer) {
        this.writer = writer;
    }

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        HttpStatusCode status = HttpStatus.INTERNAL_SERVER_ERROR;
        if (ex instanceof ResponseStatusException rse) {
            status = rse.getStatusCode();
        } else if (isServiceDown(ex)) {
            status = HttpStatus.SERVICE_UNAVAILABLE;
        }
        String code = codeFor(status);
        String message = status.value() >= 500 && status.value() != 503 && status.value() != 504
                ? "Error interno del servidor"
                : messageFor(status);

        try (MDC.MDCCloseable ignored = MDC.putCloseable(TraceIdFilter.TRACE_KEY, String.valueOf(TraceIdFilter.getTraceId(exchange)))) {
            log.error("Error en gateway: status={} causa={}", status.value(), ex.toString());
        }
        return writer.write(exchange, status, code, message);
    }

    /** Contenedor inexistente, conexion rechazada o sin respuesta al conectar. */
    private boolean isServiceDown(Throwable ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof UnknownHostException || cause instanceof ConnectException) {
                return true;
            }
        }
        return false;
    }

    private String codeFor(HttpStatusCode status) {
        return switch (status.value()) {
            case 400 -> "INVALID_DATA";
            case 401 -> "TOKEN_INVALID";
            case 403 -> "ACCESS_DENIED";
            case 404 -> "NOT_FOUND";
            case 503 -> "SERVICE_UNAVAILABLE";
            case 504 -> "GATEWAY_TIMEOUT";
            default -> "INTERNAL_ERROR";
        };
    }

    private String messageFor(HttpStatusCode status) {
        return switch (status.value()) {
            case 404 -> "Recurso o ruta no encontrada";
            case 503 -> "El servicio no esta disponible";
            case 504 -> "El servicio tardo demasiado en responder";
            default -> "Solicitud no valida";
        };
    }
}
