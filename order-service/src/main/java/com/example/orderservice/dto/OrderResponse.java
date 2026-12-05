package com.example.orderservice.dto;

import com.example.orderservice.entity.Order;
import com.example.orderservice.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderResponse(Long id, Long userId, Long productId, Integer quantity,
                            BigDecimal totalPrice, OrderStatus status, Instant createdAt) {

    public static OrderResponse from(Order o) {
        return new OrderResponse(o.getId(), o.getUserId(), o.getProductId(), o.getQuantity(),
                o.getTotalPrice(), o.getStatus(), o.getCreatedAt());
    }
}
