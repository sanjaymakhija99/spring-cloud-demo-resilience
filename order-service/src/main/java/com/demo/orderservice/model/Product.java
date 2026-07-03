package com.demo.orderservice.model;

import lombok.Data;
import java.math.BigDecimal;

/** Mirror of product-service's Product — received via Feign. */
@Data
public class Product {
    private Long id;
    private String name;
    private String description;
    private BigDecimal price;
    private Integer stockQuantity;
}
