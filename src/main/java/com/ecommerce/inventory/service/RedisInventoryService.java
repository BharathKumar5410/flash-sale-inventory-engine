package com.ecommerce.inventory.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

import java.util.Collections;

@Service
public class RedisInventoryService {

    private final StringRedisTemplate stringRedisTemplate;
    private final RedisScript<Long> stockDecrementScript;

    public RedisInventoryService(StringRedisTemplate stringRedisTemplate, RedisScript<Long> stockDecrementScript) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.stockDecrementScript = stockDecrementScript;
    }

    public void initializeStock(Long productId, Integer stockCount) {
        stringRedisTemplate.opsForValue().set("product:stock:" + productId, String.valueOf(stockCount));
    }

    public Long decrementStock(Long productId, Integer quantity) {
        String key = "product:stock:" + productId;
        return stringRedisTemplate.execute(
                stockDecrementScript,
                Collections.singletonList(key),
                String.valueOf(quantity)
        );
    }

    // Method to roll back stock in case of a database failure
    public void revertStock(Long productId, Integer quantity) {
        String key = "product:stock:" + productId;
        stringRedisTemplate.opsForValue().increment(key, quantity);
    }
}