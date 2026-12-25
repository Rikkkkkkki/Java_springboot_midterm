package com.tatia.ecommerce.controller;

import com.tatia.ecommerce.dto.ApiError;
import com.tatia.ecommerce.dto.ApiMessage;
import com.tatia.ecommerce.dto.ProductRequest;
import com.tatia.ecommerce.dto.ProductResponse;
import com.tatia.ecommerce.i18n.Messages;
import com.tatia.ecommerce.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/products")
@Tag(name = "Products", description = "Manage products, search the catalog and upload product images")
public class ProductController {

    private static final String PRICE_NOT_NEGATIVE = "{validation.price.notNegative}";

    private final ProductService productService;
    private final Messages messages;

    public ProductController(ProductService productService, Messages messages) {
        this.productService = productService;
        this.messages = messages;
    }

    @PostMapping
    @Operation(summary = "Create a product", description = "Creates a product and links it to the given category ids.")
    @ApiResponse(responseCode = "201", description = "Product created")
    @ApiResponse(responseCode = "400", description = "Validation failed", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "A category id does not exist", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.create(request));
    }

    @GetMapping
    @Operation(summary = "List, search and filter products",
            description = "Server-side pagination and sorting, e.g. ?page=0&size=10&sort=price,desc. "
                    + "All filters are optional and can be combined.")
    @ApiResponse(responseCode = "200", description = "Page of products")
    @ApiResponse(responseCode = "400", description = "Invalid filter or sort parameter", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<Page<ProductResponse>> getAll(
            @Parameter(description = "Part of the product name (case-insensitive)") @RequestParam(required = false) String name,
            @Parameter(description = "Only products in this category") @RequestParam(required = false) Long categoryId,
            @Parameter(description = "Minimum price (inclusive)") @RequestParam(required = false) @PositiveOrZero(message = PRICE_NOT_NEGATIVE) BigDecimal minPrice,
            @Parameter(description = "Maximum price (inclusive)") @RequestParam(required = false) @PositiveOrZero(message = PRICE_NOT_NEGATIVE) BigDecimal maxPrice,
            @ParameterObject @PageableDefault(size = 10, sort = "id") Pageable pageable) {
        return ResponseEntity.ok(productService.getAll(name, categoryId, minPrice, maxPrice, pageable));
    }

    @GetMapping("/search")
    @Operation(summary = "Search products by name", description = "Case-insensitive 'contains' search on the product name.")
    @ApiResponse(responseCode = "200", description = "Page of matching products")
    public ResponseEntity<Page<ProductResponse>> searchByName(
            @Parameter(description = "Part of the product name", required = true) @RequestParam @NotBlank(message = "{validation.search.name.required}") String name,
            @ParameterObject @PageableDefault(size = 10, sort = "name") Pageable pageable) {
        return ResponseEntity.ok(productService.searchByName(name, pageable));
    }

    @GetMapping("/price-range")
    @Operation(summary = "Find products within a price range", description = "Returns products whose price is between minPrice and maxPrice (inclusive).")
    @ApiResponse(responseCode = "200", description = "Page of products in range")
    @ApiResponse(responseCode = "400", description = "Invalid price range", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<Page<ProductResponse>> getByPriceRange(
            @Parameter(description = "Minimum price", required = true) @RequestParam @PositiveOrZero(message = PRICE_NOT_NEGATIVE) BigDecimal minPrice,
            @Parameter(description = "Maximum price", required = true) @RequestParam @PositiveOrZero(message = PRICE_NOT_NEGATIVE) BigDecimal maxPrice,
            @ParameterObject @PageableDefault(size = 10, sort = "price") Pageable pageable) {
        return ResponseEntity.ok(productService.getByPriceRange(minPrice, maxPrice, pageable));
    }

    @GetMapping("/category/{categoryId}")
    @Operation(summary = "Find products of a category above a minimum price")
    @ApiResponse(responseCode = "200", description = "Page of products")
    @ApiResponse(responseCode = "404", description = "Category not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<Page<ProductResponse>> getByCategoryWithMinimumPrice(
            @Parameter(description = "Category id") @PathVariable Long categoryId,
            @Parameter(description = "Minimum price (inclusive)") @RequestParam(defaultValue = "0") @PositiveOrZero(message = PRICE_NOT_NEGATIVE) BigDecimal minPrice,
            @ParameterObject @PageableDefault(size = 10, sort = "price") Pageable pageable) {
        return ResponseEntity.ok(productService.getByCategoryWithMinimumPrice(categoryId, minPrice, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a product by id")
    @ApiResponse(responseCode = "200", description = "Product found")
    @ApiResponse(responseCode = "404", description = "Product not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<ProductResponse> getById(@Parameter(description = "Product id") @PathVariable Long id) {
        return ResponseEntity.ok(productService.getById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a product", description = "Replaces all editable fields, including the category list.")
    @ApiResponse(responseCode = "200", description = "Product updated")
    @ApiResponse(responseCode = "400", description = "Validation failed", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Product or category not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<ProductResponse> update(@Parameter(description = "Product id") @PathVariable Long id,
                                                  @Valid @RequestBody ProductRequest request) {
        return ResponseEntity.ok(productService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a product", description = "Products that appear in existing orders cannot be deleted.")
    @ApiResponse(responseCode = "200", description = "Product deleted, localized confirmation message")
    @ApiResponse(responseCode = "404", description = "Product not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Product is part of an order", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<ApiMessage> delete(@Parameter(description = "Product id") @PathVariable Long id) {
        productService.delete(id);
        return ResponseEntity.ok(ApiMessage.of(messages.get("success.product.deleted", String.valueOf(id))));
    }

    @PostMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a product image",
            description = "Accepts JPEG, PNG, GIF or WEBP up to 5 MB. The file is saved in uploads/products/ under a unique name "
                    + "and is then available at the returned imageUrl. Uploading again replaces the previous image.")
    @ApiResponse(responseCode = "200", description = "Image uploaded")
    @ApiResponse(responseCode = "400", description = "Missing, empty or unsupported file", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Product not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "413", description = "File too large", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<ProductResponse> uploadImage(
            @Parameter(description = "Product id") @PathVariable Long id,
            @Parameter(description = "Image file") @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(productService.uploadImage(id, file));
    }
}
