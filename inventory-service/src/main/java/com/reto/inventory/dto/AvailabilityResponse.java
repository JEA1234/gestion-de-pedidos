package com.reto.inventory.dto;

import java.util.List;

public record AvailabilityResponse(boolean available, List<ItemAvailability> items) {
}
