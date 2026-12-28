package com.shopstack.catalog.api;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductSnapshot(UUID id, String name, BigDecimal price, int availableStock) {
}