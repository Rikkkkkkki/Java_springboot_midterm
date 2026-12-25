package com.tatia.ecommerce.controller;

import com.tatia.ecommerce.dto.ApiError;
import com.tatia.ecommerce.dto.ApiMessage;
import com.tatia.ecommerce.dto.CustomerSpendingResponse;
import com.tatia.ecommerce.dto.OrderRequest;
import com.tatia.ecommerce.dto.OrderResponse;
import com.tatia.ecommerce.dto.OrderStatusUpdateRequest;
import com.tatia.ecommerce.i18n.Messages;
import com.tatia.ecommerce.service.OrderService;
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
import org.springframework.data.domain.Sort;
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

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@Tag(name = "Orders", description = "Place orders and track their status")
public class OrderController {

    private final OrderService orderService;
    private final Messages messages;

    public OrderController(OrderService orderService, Messages messages) {
        this.orderService = orderService;
        this.messages = messages;
    }

    @PostMapping
    @Operation(summary = "Place an order",
            description = "Prices and the total are calculated on the server from current product prices. "
                    + "Stock is reduced in the same transaction; if any item fails, nothing is saved.")
    @ApiResponse(responseCode = "201", description = "Order placed")
    @ApiResponse(responseCode = "400", description = "Validation failed", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "User or product not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Insufficient stock", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<OrderResponse> placeOrder(@Valid @RequestBody OrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.placeOrder(request));
    }

    @GetMapping
    @Operation(summary = "List all orders", description = "Paginated, newest first by default.")
    @ApiResponse(responseCode = "200", description = "Page of orders")
    public ResponseEntity<Page<OrderResponse>> getAll(
            @ParameterObject @PageableDefault(size = 10, sort = "orderDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(orderService.getAll(pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an order by id")
    @ApiResponse(responseCode = "200", description = "Order found")
    @ApiResponse(responseCode = "404", description = "Order not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<OrderResponse> getById(@Parameter(description = "Order id") @PathVariable Long id) {
        return ResponseEntity.ok(orderService.getById(id));
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "List orders of a user", description = "Purchase history of one customer, newest first by default.")
    @ApiResponse(responseCode = "200", description = "Page of the user's orders")
    @ApiResponse(responseCode = "404", description = "User not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<Page<OrderResponse>> getByUser(
            @Parameter(description = "User id") @PathVariable Long userId,
            @ParameterObject @PageableDefault(size = 10, sort = "orderDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(orderService.getByUser(userId, pageable));
    }

    @GetMapping("/reports/customer-spending")
    @Operation(summary = "Total spending per customer", description = "Sums order totals per user, excluding cancelled orders, highest first.")
    @ApiResponse(responseCode = "200", description = "Spending report")
    public ResponseEntity<List<CustomerSpendingResponse>> getSpendingPerCustomer() {
        return ResponseEntity.ok(orderService.getSpendingPerCustomer());
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "Change order status",
            description = "Allowed flow: PENDING -> PAID -> SHIPPED -> DELIVERED. "
                    + "PENDING or PAID orders can be CANCELLED, which returns items to stock.")
    @ApiResponse(responseCode = "200", description = "Status updated")
    @ApiResponse(responseCode = "400", description = "Invalid status or transition", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Order not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<OrderResponse> updateStatus(@Parameter(description = "Order id") @PathVariable Long id,
                                                      @Valid @RequestBody OrderStatusUpdateRequest request) {
        return ResponseEntity.ok(orderService.updateStatus(id, request.status()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an order", description = "Deletes the order and its items. Stock is returned if the order had not shipped yet.")
    @ApiResponse(responseCode = "200", description = "Order deleted, localized confirmation message")
    @ApiResponse(responseCode = "404", description = "Order not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<ApiMessage> delete(@Parameter(description = "Order id") @PathVariable Long id) {
        orderService.delete(id);
        return ResponseEntity.ok(ApiMessage.of(messages.get("success.order.deleted", String.valueOf(id))));
    }
}
