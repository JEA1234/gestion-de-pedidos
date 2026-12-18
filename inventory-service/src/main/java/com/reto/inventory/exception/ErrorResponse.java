package com.reto.inventory.exception;

import java.time.Instant;

/** Formato de error exigido por el reto: { timestamp, status, code, message, traceId } */
public record ErrorResponse(Instant timestamp, int status, String code, String message, String traceId) {

    public static ErrorResponse of(int status, String code, String message, String traceId) {
        return new ErrorResponse(Instant.now(), status, code, message, traceId);
    }
}
