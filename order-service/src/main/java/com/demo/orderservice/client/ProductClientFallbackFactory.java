package com.demo.orderservice.client;

import com.demo.orderservice.model.Product;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * FallbackFactory lets us inspect the exception that caused the fallback,
 * unlike a plain @Component fallback which only knows "something went wrong".
 *
 * Spring Cloud OpenFeign calls create(cause) whenever:
 *   - product-service is down (connection refused / timeout)
 *   - The Resilience4j circuit breaker is OPEN
 *   - A call exceeds the TimeLimiter threshold
 */
@Slf4j
@Component
public class ProductClientFallbackFactory implements FallbackFactory<ProductClient> {

    @Override
    public ProductClient create(Throwable cause) {
        return new ProductClient() {

            @Override
            public ResponseEntity<List<Product>> getAllProducts() {
                log.warn("[Fallback] getAllProducts failed: {}: {}",
                        cause.getClass().getSimpleName(), cause.getMessage());
                return ResponseEntity.ok(Collections.emptyList());
            }

            @Override
            public ResponseEntity<Product> getProductById(Long id) {
                log.warn("[Fallback] getProductById({}) failed: {}: {}",
                        id, cause.getClass().getSimpleName(), cause.getMessage());
                return ResponseEntity.ok(null);
            }

            @Override
            public ResponseEntity<Boolean> productExists(Long id) {
                log.warn("[Fallback] productExists({}) failed: {}: {}",
                        id, cause.getClass().getSimpleName(), cause.getMessage());
                return ResponseEntity.ok(false);
            }
        };
    }
}
