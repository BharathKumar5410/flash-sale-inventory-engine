package com.ecommerce.inventory.service;

import com.ecommerce.inventory.dto.OrderRequest;
import com.ecommerce.inventory.model.Order;
import com.ecommerce.inventory.model.Product;
import com.ecommerce.inventory.repository.OrderRepository;
import com.ecommerce.inventory.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class OrderService {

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
                .status("SUCCESS")
                .createdAt(LocalDateTime.now())
                .build();

        return orderRepository.save(order);
    }
}
