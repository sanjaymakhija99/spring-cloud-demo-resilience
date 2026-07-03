package com.demo.orderservice.client;

import com.demo.orderservice.model.Product;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

/**
 * Feign client for product-service.
 *
 * fallbackFactory gives us the actual exception that triggered the fallback,
 * so we can log it properly and return meaningful responses.
 * Feign resolves "product-service" from Eureka — no hard-coded URL needed.
 */
@FeignClient(name = "product-service", fallbackFactory = ProductClientFallbackFactory.class)
public interface ProductClient {

    @GetMapping("/api/products")
    ResponseEntity<List<Product>> getAllProducts();

    @GetMapping("/api/products/{id}")
    ResponseEntity<Product> getProductById(@PathVariable("id") Long id);

    @GetMapping("/api/products/exists/{id}")
    ResponseEntity<Boolean> productExists(@PathVariable("id") Long id);
}
