package com.scalecart.product.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class ProductDtos {
    public record ProductRequest(@NotBlank String name, @Size(max = 2000) String description, @NotNull @DecimalMin(value = "0.01") BigDecimal price, @NotBlank String category, Boolean active) {}
    public record ProductResponse(Long id, String name, String description, BigDecimal price, String category, boolean active) {}
}
