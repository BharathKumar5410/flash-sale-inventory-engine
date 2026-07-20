package com.ecommerce.inventory.service;

import com.ecommerce.inventory.dto.OrderRequest;
import com.ecommerce.inventory.model.Order;
import com.ecommerce.inventory.model.Product;
import com.ecommerce.inventory.repository.OrderRepository;
import com.ecommerce.inventory.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.ecommerce.inventory.model.OrderStatus;

import java.time.LocalDateTime;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    public OrderService(ProductRepository productRepository, OrderRepository orderRepository) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional
    public Order createStandardOrder(OrderRequest request) {
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new RuntimeException("Product not found"));

        if (product.getStockCount() < request.getQuantity()) {
            throw new RuntimeException("Insufficient stock");
        }

        product.setStockCount(product.getStockCount() - request.getQuantity());
        productRepository.save(product);

        Order order = Order.builder()
                .productId(product.getId())
                .userId(request.getUserId())
                .quantity(request.getQuantity())
                .status(OrderStatus.SUCCESS)
                .createdAt(LocalDateTime.now())
                .build();

        return orderRepository.save(order);
    }

    @Transactional
    public Order createPendingOrder(OrderRequest request) {
        Order order = Order.builder()
                .productId(request.getProductId())
                .userId(request.getUserId())
                .quantity(request.getQuantity())
                .status(OrderStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();
        return orderRepository.save(order);
    }

    @Transactional
    public void processOrderInDatabase(Long orderId, Long productId, Integer quantity) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));

        // 1. Strict Idempotency Check
        // If RabbitMQ duplicates the message, we silently drop it to prevent double-deduction
        if (order.getStatus() == OrderStatus.SUCCESS || order.getStatus() == OrderStatus.FAILED) {
	    log.info("Skipping duplicate processing for order {}", orderId);
            return; 
        }

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found: " + productId));

        // 2. Protect PostgreSQL
        // Hard validation to prevent database inventory from dropping below zero
        if (product.getStockCount() < quantity) {
            throw new IllegalStateException("Insufficient database stock for product: " + productId);
        }

        // 3. Apply changes
        product.setStockCount(product.getStockCount() - quantity);
        productRepository.save(product);

        order.setStatus(OrderStatus.SUCCESS);
        orderRepository.save(order);
    }

    @Transactional
    public void markOrderAsFailed(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));

        // Idempotency for the failure path
        if (order.getStatus() == OrderStatus.FAILED) {
            return;
        }
        
        // Safety guard against race conditions
        if (order.getStatus() == OrderStatus.SUCCESS) {
    		log.info("Order already completed. Skipping compensation.");
    		return;
	}

        order.setStatus(OrderStatus.FAILED);
        orderRepository.save(order);
    }

    public Order getOrder(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));
    }
}