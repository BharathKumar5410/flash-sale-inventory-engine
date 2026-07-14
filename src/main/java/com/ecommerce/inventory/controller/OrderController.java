package com.ecommerce.inventory.controller;

import com.ecommerce.inventory.dto.OrderRequest;
import com.ecommerce.inventory.dto.OrderResponse;
import com.ecommerce.inventory.model.Order;
import com.ecommerce.inventory.service.OrderService;
import com.ecommerce.inventory.service.RedisInventoryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;
    private final RedisInventoryService redisInventoryService;

    public OrderController(OrderService orderService, RedisInventoryService redisInventoryService) {
        this.orderService = orderService;
        this.redisInventoryService = redisInventoryService;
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

    @PostMapping("/redis-check")
    public ResponseEntity<OrderResponse> redisCheckOrder(@RequestBody OrderRequest request) {
        Long result = redisInventoryService.decrementStock(request.getProductId(), request.getQuantity());
        
        if (result != null && result == 1L) {
            return ResponseEntity.ok(OrderResponse.builder()
                    .status("RESERVED")
                    .message("Stock successfully reserved in memory")
                    .build());
        } else if (result != null && result == 0L) {
            return ResponseEntity.badRequest().body(OrderResponse.builder()
                    .status("FAILED")
                    .message("Out of Stock")
                    .build());
        } else {
            return ResponseEntity.badRequest().body(OrderResponse.builder()
                    .status("FAILED")
                    .message("Product not found in Redis")
                    .build());
        }
    }
}
