package com.demo.orderservice.client;

import com.demo.orderservice.model.Product;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * Fallback implementation executed when product-service is unavailable.
 * Returns safe defaults instead of propagating an error to the caller.
 */
@Slf4j
@Component
public class ProductClientFallback implements ProductClient {

    @Override
    public ResponseEntity<List<Product>> getAllProducts() {
        log.warn("Fallback: product-service unavailable — returning empty product list");
        return ResponseEntity.ok(Collections.emptyList());
    }

    @Override
    public ResponseEntity<Product> getProductById(Long id) {
        log.warn("Fallback: product-service unavailable — cannot fetch product {}", id);
        return ResponseEntity.ok(null);
    }

    @Override
    public ResponseEntity<Boolean> productExists(Long id) {
        log.warn("Fallback: product-service unavailable — assuming product {} does not exist", id);
        return ResponseEntity.ok(false);
    }
}
