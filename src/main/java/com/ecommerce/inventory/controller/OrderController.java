package com.ecommerce.inventory.controller;

import com.ecommerce.inventory.dto.OrderPlacedEvent;
import com.ecommerce.inventory.dto.OrderRequest;
import com.ecommerce.inventory.dto.OrderResponse;
import com.ecommerce.inventory.model.Order;
import com.ecommerce.inventory.service.OrderMessageSender;
import com.ecommerce.inventory.service.OrderService;
import com.ecommerce.inventory.service.RedisInventoryService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;
    private final RedisInventoryService redisInventoryService;
    private final OrderMessageSender orderMessageSender;

    public OrderController(OrderService orderService, RedisInventoryService redisInventoryService, OrderMessageSender orderMessageSender) {
        this.orderService = orderService;
        this.redisInventoryService = redisInventoryService;
        this.orderMessageSender = orderMessageSender;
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

    @PostMapping("/flash-sale")
    public ResponseEntity<OrderResponse> flashSaleOrder(@RequestBody OrderRequest request) {
        Long result = redisInventoryService.decrementStock(request.getProductId(), request.getQuantity());
        
        if (result != null && result == 1L) {

            Order order=null;

            try {


                // 1. Create PENDING order
                order = orderService.createPendingOrder(request);

                // 2. Publish to RabbitMQ
                OrderPlacedEvent event = OrderPlacedEvent.builder()
                        .orderId(order.getId())
                        .productId(request.getProductId())
                        .userId(request.getUserId())
                        .quantity(request.getQuantity())
                        .build();

                orderMessageSender.sendOrderMessage(event);

                // 3. Return immediately
                return ResponseEntity.ok(
                        OrderResponse.builder()
                                .orderId(order.getId())
                                .status("RESERVED")
                                .message("Stock successfully reserved")
                                .build());

            } catch (Exception ex) {

                // Database failed before RabbitMQ.
                // Restore Redis stock immediately.
                redisInventoryService.revertStock(
                        request.getProductId(),
                        request.getQuantity());

                // RabbitMQ fails before publish
                if(order != null){
                    orderService.markOrderAsFailed(order.getId());
                }

                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(OrderResponse.builder()
                                .orderId(order.getId())
                                .status("FAILED")
                                .message("Unable to process order. Please try again.")
                                .build());
            }
            
        } else if (result != null && result == 0L) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(OrderResponse.builder()
                .status("FAILED")
                .message("Out of stock")
                .build());

        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(OrderResponse.builder()
                .status("FAILED")
                .message("Product not found")
                .build());

        }
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<Order> getOrder(@PathVariable Long orderId) {
        try {
            Order order = orderService.getOrder(orderId);
            return ResponseEntity.ok(order);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }
}
