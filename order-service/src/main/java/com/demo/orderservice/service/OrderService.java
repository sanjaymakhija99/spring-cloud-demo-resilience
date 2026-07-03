package com.demo.orderservice.service;

import com.demo.orderservice.client.ProductClient;
import com.demo.orderservice.exception.ProductServiceUnavailableException;
import com.demo.orderservice.model.Order;
import com.demo.orderservice.model.OrderRequest;
import com.demo.orderservice.model.Product;
import com.demo.orderservice.repository.OrderRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductClient productClient;

    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    public Optional<Order> getOrderById(Long id) {
        return orderRepository.findById(id);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Circuit Breaker + Retry applied at service layer
    //
    // Execution order (outermost → innermost):
    //   Retry  →  CircuitBreaker  →  actual Feign call
    //
    // So: Retry fires first. Each attempt goes through the CircuitBreaker.
    // If the CB is OPEN the retry is short-circuited immediately.
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Creates an order.
     * - @Retry:          up to 3 attempts with exponential back-off (500 ms, 1 s, 2 s)
     * - @CircuitBreaker: trips OPEN after 50 % failure rate over 10 calls;
     *                    falls back to createOrderFallback()
     */
    @Retry(name = "productService", fallbackMethod = "createOrderRetryFallback")
    @CircuitBreaker(name = "productService", fallbackMethod = "createOrderFallback")
    public Order createOrder(OrderRequest request) {
        log.info("[Attempt] Creating order for productId={} qty={}",
                request.getProductId(), request.getQuantity());

        // Feign call 1 — verify product exists
        ResponseEntity<Boolean> existsResp = productClient.productExists(request.getProductId());
        if (!Boolean.TRUE.equals(existsResp.getBody())) {
            throw new IllegalArgumentException("Product not found: " + request.getProductId());
        }

        // Feign call 2 — fetch price
        ResponseEntity<Product> productResp = productClient.getProductById(request.getProductId());
        Product product = productResp.getBody();
        if (product == null) {
            throw new IllegalStateException("Could not retrieve product details");
        }

        Order order = Order.builder()
                .productId(product.getId())
                .productName(product.getName())
                .quantity(request.getQuantity())
                .totalPrice(product.getPrice().multiply(BigDecimal.valueOf(request.getQuantity())))
                .status("CONFIRMED")
                .createdAt(LocalDateTime.now())
                .build();

        Order saved = orderRepository.save(order);
        log.info("[Success] Order id={} created", saved.getId());
        return saved;
    }

    // ── Retry exhausted fallback ──────────────────────────────────────────────
    // Called after all retry attempts are exhausted (before the CB fallback).
    // Signature must match the primary method + Throwable at the end.
    private Order createOrderRetryFallback(OrderRequest request, Throwable t) {
        log.warn("[Retry exhausted] productId={} — {}", request.getProductId(), t.getMessage());
        return buildPendingOrder(request, "RETRY_EXHAUSTED");
    }

    // ── Circuit Breaker open fallback ─────────────────────────────────────────
    // Called when the circuit is OPEN (or a non-retryable exception occurs).
    private Order createOrderFallback(OrderRequest request, Throwable t) {
        log.error("[Circuit OPEN] productId={} — falling back. Cause: {}",
                request.getProductId(), t.getMessage());
        return buildPendingOrder(request, "PENDING_RETRY");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Get single product with circuit breaker protection
    // ─────────────────────────────────────────────────────────────────────────

    @CircuitBreaker(name = "productService", fallbackMethod = "getProductFallback")
    @Retry(name = "productService", fallbackMethod = "getProductRetryFallback")
    public Product getProduct(Long id) {
        log.info("[Attempt] Fetching product id={}", id);
        ResponseEntity<Product> resp = productClient.getProductById(id);
        Product p = resp.getBody();
        if (p == null) throw new IllegalStateException("Empty product response for id=" + id);
        return p;
    }

    private Product getProductRetryFallback(Long id, Throwable t) {
        log.warn("[Retry exhausted] getProduct({}) — {}", id, t.getMessage());
        throw new ProductServiceUnavailableException("product-service unavailable after retries", t);
    }

    private Product getProductFallback(Long id, Throwable t) {
        log.error("[Circuit OPEN] getProduct({}) — {}", id, t.getMessage());
        throw new ProductServiceUnavailableException("product-service circuit is OPEN", t);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Order buildPendingOrder(OrderRequest request, String status) {
        return Order.builder()
                .productId(request.getProductId())
                .productName("UNKNOWN — service unavailable")
                .quantity(request.getQuantity())
                .totalPrice(BigDecimal.ZERO)
                .status(status)
                .createdAt(LocalDateTime.now())
                .build();
    }
}
