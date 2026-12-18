package com.reto.inventory.exception;

import com.reto.inventory.trace.TraceIdFilter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.ServerWebInputException;

import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** Errores de negocio: producto inexistente, stock insuficiente, etc. */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusiness(BusinessException ex, ServerWebExchange exchange) {
        ErrorCode code = ex.getErrorCode();
        log.warn("Error de negocio {}: {}", code, ex.getMessage());
        return build(code.getStatus(), code.name(), ex.getMessage(), exchange);
    }

    /** Errores de @Valid (campos obligatorios, cantidades negativas...). */
    @ExceptionHandler(WebExchangeBindException.class)
    public ResponseEntity<ErrorResponse> handleValidation(WebExchangeBindException ex, ServerWebExchange exchange) {
        String message = ex.getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return build(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_DATA.name(), message, exchange);
    }

    /** JSON mal formado o tipos incorrectos (por ejemplo, texto en lugar de número). */
    @ExceptionHandler(ServerWebInputException.class)
    public ResponseEntity<ErrorResponse> handleInput(ServerWebInputException ex, ServerWebExchange exchange) {
        return build(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_DATA.name(), "Solicitud inválida", exchange);
    }

    /** Rutas inexistentes, métodos no permitidos, etc. */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> handleStatus(ResponseStatusException ex, ServerWebExchange exchange) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        if (status == null) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }
        return build(status, status.name(), ex.getReason() != null ? ex.getReason() : status.getReasonPhrase(), exchange);
    }

    /** Cualquier otro error inesperado. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex, ServerWebExchange exchange) {
        log.error("Error interno", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR.name(),
                "Ocurrió un error interno", exchange);
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String code, String message,
                                                ServerWebExchange exchange) {
        String traceId = TraceIdFilter.getTraceId(exchange);
        return ResponseEntity.status(status).body(ErrorResponse.of(status.value(), code, message, traceId));
    }
}
