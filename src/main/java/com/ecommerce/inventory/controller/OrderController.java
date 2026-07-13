package com.ecommerce.inventory.controller;

import com.ecommerce.inventory.dto.OrderRequest;
import com.ecommerce.inventory.model.Order;
import com.ecommerce.inventory.service.OrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/standard")
    public ResponseEntity<?> createStandardOrder(@RequestBody OrderRequest request) {
        try {
            Order order = orderService.createStandardOrder(request);
            return ResponseEntity.ok(order);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}
