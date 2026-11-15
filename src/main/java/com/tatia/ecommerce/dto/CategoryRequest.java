package com.tatia.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Data used to create or update a category")
public record CategoryRequest(

        @Schema(example = "Electronics")
        @NotBlank(message = "Category name is required")
        @Size(min = 2, max = 100, message = "Category name must be between 2 and 100 characters")
        String name,

        @Schema(example = "Phones, laptops and accessories")
        @Size(max = 500, message = "Description must be at most 500 characters")
        String description
) {
}
