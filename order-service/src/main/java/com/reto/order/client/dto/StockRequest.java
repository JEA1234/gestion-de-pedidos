package com.reto.order.client.dto;

import java.util.List;

public record StockRequest(List<StockItem> items) {
}
