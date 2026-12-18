package com.reto.order.client.dto;

import java.util.List;

public record AvailabilityResponse(boolean available, List<ItemAvailability> items) {
}
