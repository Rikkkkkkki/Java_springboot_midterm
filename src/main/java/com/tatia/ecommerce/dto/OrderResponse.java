package com.tatia.ecommerce.dto;

import com.tatia.ecommerce.entity.Order;
import com.tatia.ecommerce.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
        Long id,
        LocalDateTime orderDate,
        OrderStatus status,
        BigDecimal totalPrice,
        Long userId,
        String userName,
        List<OrderItemResponse> items
) {

    public static OrderResponse from(Order order) {
        List<OrderItemResponse> items = order.getItems().stream()
                .map(OrderItemResponse::from)
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getOrderDate(),
                order.getStatus(),
                order.getTotalPrice(),
                order.getUser().getId(),
                order.getUser().getName(),
                items
        );
    }
}
