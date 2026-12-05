package com.example.orderservice.service;

import com.example.orderservice.client.ProductClient;
import com.example.orderservice.client.UserClient;
import com.example.orderservice.client.dto.ProductDto;
import com.example.orderservice.dto.OrderRequest;
import com.example.orderservice.dto.OrderResponse;
import com.example.orderservice.entity.Order;
import com.example.orderservice.entity.OrderStatus;
import com.example.orderservice.exception.ResourceNotFoundException;
import com.example.orderservice.repository.OrderRepository;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final UserClient userClient;
    private final ProductClient productClient;

    public List<OrderResponse> findAll(Long userId) {
        List<Order> orders = userId == null ? orderRepository.findAll() : orderRepository.findByUserId(userId);
        return orders.stream().map(OrderResponse::from).toList();
    }

    public OrderResponse findById(Long id) {
        return OrderResponse.from(orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order " + id + " not found")));
    }

    @Transactional
    public OrderResponse create(OrderRequest request) {
        try {
            userClient.getUser(request.userId());
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("User " + request.userId() + " not found");
        }

        ProductDto product;
        try {
            product = productClient.getProduct(request.productId());
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Product " + request.productId() + " not found");
        }

        Order order = new Order();
        order.setUserId(request.userId());
        order.setProductId(request.productId());
        order.setQuantity(request.quantity());
        order.setTotalPrice(product.price().multiply(BigDecimal.valueOf(request.quantity())));
        order.setStatus(OrderStatus.CREATED);
        return OrderResponse.from(orderRepository.save(order));
    }
}
