package com.tatia.ecommerce.dto;

import com.tatia.ecommerce.entity.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Data used to create or update a user")
public record UserRequest(

        @Schema(example = "Tatia Beridze")
        @NotBlank(message = "{validation.user.name.required}")
        @Size(min = 2, max = 100, message = "{validation.user.name.size}")
        String name,

        @Schema(example = "tatia@example.com")
        @NotBlank(message = "{validation.user.email.required}")
        @Email(message = "{validation.user.email.format}")
        @Size(max = 150, message = "{validation.user.email.size}")
        String email,

        @Schema(example = "secret123", accessMode = Schema.AccessMode.WRITE_ONLY)
        @NotBlank(message = "{validation.user.password.required}")
        @Size(min = 6, max = 100, message = "{validation.user.password.size}")
        String password,

        @Schema(description = "Defaults to CUSTOMER when omitted", example = "CUSTOMER")
        Role role
) {
}
