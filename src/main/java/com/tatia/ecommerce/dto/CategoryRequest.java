package com.tatia.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Data used to create or update a category")
public record CategoryRequest(

        @Schema(example = "Electronics")
        @NotBlank(message = "{validation.category.name.required}")
        @Size(min = 2, max = 100, message = "{validation.category.name.size}")
        String name,

        @Schema(example = "Phones, laptops and accessories")
        @Size(max = 500, message = "{validation.category.description.size}")
        String description
) {
}
