package com.ecommerce.inventory.dto;

import lombok.Data;

@Data
public class OrderRequest {
    private Long productId;
    private Long userId;
    private Integer quantity;
}
