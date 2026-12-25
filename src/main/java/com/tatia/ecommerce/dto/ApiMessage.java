package com.tatia.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Localized status message returned by operations that have no other response body")
public record ApiMessage(
        LocalDateTime timestamp,
        @Schema(example = "პროდუქტი ID-ით 5 წარმატებით წაიშალა") String message
) {

    public static ApiMessage of(String message) {
        return new ApiMessage(LocalDateTime.now(), message);
    }
}
