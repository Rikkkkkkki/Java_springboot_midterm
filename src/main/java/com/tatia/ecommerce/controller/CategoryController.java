package com.tatia.ecommerce.controller;

import com.tatia.ecommerce.dto.ApiError;
import com.tatia.ecommerce.dto.ApiMessage;
import com.tatia.ecommerce.dto.CategoryRequest;
import com.tatia.ecommerce.dto.CategoryResponse;
import com.tatia.ecommerce.i18n.Messages;
import com.tatia.ecommerce.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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

import java.util.List;

@RestController
@RequestMapping("/api/categories")
@Tag(name = "Categories", description = "Manage product categories")
public class CategoryController {

    private final CategoryService categoryService;
    private final Messages messages;

    public CategoryController(CategoryService categoryService, Messages messages) {
        this.categoryService = categoryService;
        this.messages = messages;
    }

    @PostMapping
    @Operation(summary = "Create a category")
    @ApiResponse(responseCode = "201", description = "Category created")
    @ApiResponse(responseCode = "400", description = "Validation failed", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Category name already exists", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<CategoryResponse> create(@Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(categoryService.create(request));
    }

    @GetMapping
    @Operation(summary = "List all categories", description = "Returns every category sorted by name.")
    @ApiResponse(responseCode = "200", description = "List of categories")
    public ResponseEntity<List<CategoryResponse>> getAll() {
        return ResponseEntity.ok(categoryService.getAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a category by id")
    @ApiResponse(responseCode = "200", description = "Category found")
    @ApiResponse(responseCode = "404", description = "Category not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<CategoryResponse> getById(@Parameter(description = "Category id") @PathVariable Long id) {
        return ResponseEntity.ok(categoryService.getById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a category")
    @ApiResponse(responseCode = "200", description = "Category updated")
    @ApiResponse(responseCode = "400", description = "Validation failed", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Category not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Category name already exists", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<CategoryResponse> update(@Parameter(description = "Category id") @PathVariable Long id,
                                                   @Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.ok(categoryService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a category", description = "Removes the category and unlinks it from its products. The products themselves are kept.")
    @ApiResponse(responseCode = "200", description = "Category deleted, localized confirmation message")
    @ApiResponse(responseCode = "404", description = "Category not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<ApiMessage> delete(@Parameter(description = "Category id") @PathVariable Long id) {
        categoryService.delete(id);
        return ResponseEntity.ok(ApiMessage.of(messages.get("success.category.deleted", String.valueOf(id))));
    }
}
