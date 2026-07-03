package com.demo.orderservice.controller;

import com.demo.orderservice.client.ProductClient;
import com.demo.orderservice.model.Order;
import com.demo.orderservice.model.OrderRequest;
import com.demo.orderservice.model.Product;
import com.demo.orderservice.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final ProductClient productClient;  // Feign client can also be used directly in controllers

    @GetMapping
    public ResponseEntity<List<Order>> getAllOrders() {
        return ResponseEntity.ok(orderService.getAllOrders());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Order> getOrder(@PathVariable Long id) {
        return orderService.getOrderById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Order> createOrder(@RequestBody OrderRequest request) {
        try {
            Order order = orderService.createOrder(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(order);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Convenience endpoint: proxy a product lookup through order-service.
     * Shows how Feign calls are transparent to callers.
     */
    @GetMapping("/products")
    public ResponseEntity<List<Product>> listAvailableProducts() {
        log.info("Proxying product list via Feign");
        return productClient.getAllProducts();
    }
}
