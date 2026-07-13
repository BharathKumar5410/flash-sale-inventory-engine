package com.ecommerce.inventory.dto;

import lombok.Data;

@Data
public class ProductRequest {
    private String name;
    private Integer stockCount;
}
