package com.reto.order.client.dto;

/** Error devuelto por Inventory Service (mismo formato estándar). */
public record RemoteError(String code, String message) {
}
