package com.shopstack.catalog.internal.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CreateProductRequest(
    @NotBlank @Size(max = 160) String name,
    @NotBlank
        @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*", message = "must be kebab-case")
        @Size(max = 180)
        String slug,
    @NotBlank @Size(max = 2000) String description,
    @NotNull @DecimalMin(value = "0.01") BigDecimal price,
    @Min(0) int stock,
    @NotBlank String categorySlug) {}
