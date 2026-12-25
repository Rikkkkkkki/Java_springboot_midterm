package com.tatia.ecommerce.controller;

import com.tatia.ecommerce.dto.ApiError;
import com.tatia.ecommerce.dto.ApiMessage;
import com.tatia.ecommerce.dto.UserRequest;
import com.tatia.ecommerce.dto.UserResponse;
import com.tatia.ecommerce.i18n.Messages;
import com.tatia.ecommerce.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users", description = "Manage customers and administrators")
public class UserController {

    private final UserService userService;
    private final Messages messages;

    public UserController(UserService userService, Messages messages) {
        this.userService = userService;
        this.messages = messages;
    }

    @PostMapping
    @Operation(summary = "Create a user", description = "Registers a new user. The password is stored as a BCrypt hash and is never returned.")
    @ApiResponse(responseCode = "201", description = "User created")
    @ApiResponse(responseCode = "400", description = "Validation failed", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Email already in use", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<UserResponse> create(@Valid @RequestBody UserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.create(request));
    }

    @GetMapping
    @Operation(summary = "List users", description = "Returns a page of users. Example: ?page=0&size=10&sort=name,asc")
    @ApiResponse(responseCode = "200", description = "Page of users")
    public ResponseEntity<Page<UserResponse>> getAll(@ParameterObject @PageableDefault(size = 10, sort = "id") Pageable pageable) {
        return ResponseEntity.ok(userService.getAll(pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a user by id")
    @ApiResponse(responseCode = "200", description = "User found")
    @ApiResponse(responseCode = "404", description = "User not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<UserResponse> getById(@Parameter(description = "User id") @PathVariable Long id) {
        return ResponseEntity.ok(userService.getById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a user", description = "Replaces name, email, password and role of an existing user.")
    @ApiResponse(responseCode = "200", description = "User updated")
    @ApiResponse(responseCode = "400", description = "Validation failed", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "User not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Email already in use", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<UserResponse> update(@Parameter(description = "User id") @PathVariable Long id,
                                               @Valid @RequestBody UserRequest request) {
        return ResponseEntity.ok(userService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a user", description = "Users who already placed orders cannot be deleted.")
    @ApiResponse(responseCode = "200", description = "User deleted, localized confirmation message")
    @ApiResponse(responseCode = "404", description = "User not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "User has orders", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<ApiMessage> delete(@Parameter(description = "User id") @PathVariable Long id) {
        userService.delete(id);
        return ResponseEntity.ok(ApiMessage.of(messages.get("success.user.deleted", String.valueOf(id))));
    }
}
