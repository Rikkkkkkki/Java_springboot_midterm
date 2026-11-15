package com.tatia.ecommerce.dto;

import com.tatia.ecommerce.entity.Product;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

public record ProductResponse(
        Long id,
        String name,
        String description,
        BigDecimal price,
        Integer stock,
        @Schema(description = "Path stored in the database, relative to the upload directory", example = "products/9b2f0c.png")
        String imagePath,
        @Schema(description = "URL where the image can be downloaded", example = "/uploads/products/9b2f0c.png")
        String imageUrl,
        List<CategoryResponse> categories,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public static ProductResponse from(Product product) {
        List<CategoryResponse> categories = product.getCategories().stream()
                .map(CategoryResponse::from)
                .sorted(Comparator.comparing(CategoryResponse::name))
                .toList();
        String imageUrl = product.getImagePath() == null ? null : "/uploads/" + product.getImagePath();

        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getStock(),
                product.getImagePath(),
                imageUrl,
                categories,
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}
