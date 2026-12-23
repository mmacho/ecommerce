package com.shopstack.catalog.internal.service;

import java.math.BigDecimal;

/** Immutable filter input for the catalog search use case. */
public record ProductFilter(
    String q, String category, BigDecimal minPrice, BigDecimal maxPrice, Boolean inStock) {}
