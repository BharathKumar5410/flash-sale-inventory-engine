package com.ecommerce.inventory.controller;

import com.ecommerce.inventory.dto.ProductRequest;
import com.ecommerce.inventory.model.Product;
import com.ecommerce.inventory.repository.ProductRepository;
import com.ecommerce.inventory.service.RedisInventoryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final ProductRepository productRepository;
    private final RedisInventoryService redisInventoryService;

    public AdminController(ProductRepository productRepository, RedisInventoryService redisInventoryService) {
        this.productRepository = productRepository;
        this.redisInventoryService = redisInventoryService;
    }

    @PostMapping("/products")
    public ResponseEntity<Product> createProduct(@RequestBody ProductRequest request) {
        Product product = Product.builder()
                .name(request.getName())
                .stockCount(request.getStockCount())
                .build();
        
        Product savedProduct = productRepository.save(product);

        // Initialize stock in Redis simultaneously
        redisInventoryService.initializeStock(savedProduct.getId(), savedProduct.getStockCount());
        
        return ResponseEntity.ok(savedProduct);
    }
}
