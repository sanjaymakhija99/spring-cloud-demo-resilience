package com.demo.apigateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Handles gateway circuit-breaker fallbacks.
 * These endpoints are only reachable via internal forward:// URIs in the route config.
 */
@Slf4j
@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @RequestMapping("/products")
    public ResponseEntity<Map<String, Object>> productsFallback(ServerWebExchange exchange) {
        logFallback("product-service", exchange);
        return buildFallbackResponse("product-service",
                "Product service is temporarily unavailable. Please try again shortly.");
    }

    @RequestMapping("/orders")
    public ResponseEntity<Map<String, Object>> ordersFallback(ServerWebExchange exchange) {
        logFallback("order-service", exchange);
        return buildFallbackResponse("order-service",
                "Order service is temporarily unavailable. Please try again shortly.");
    }

    private ResponseEntity<Map<String, Object>> buildFallbackResponse(String service, String message) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "timestamp",  LocalDateTime.now().toString(),
                "status",     503,
                "service",    service,
                "message",    message,
                "fallback",   true
        ));
    }

    private void logFallback(String service, ServerWebExchange exchange) {
        URI originalUri = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ORIGINAL_REQUEST_URL_ATTR) != null
                ? exchange.<java.util.Set<URI>>getAttribute(ServerWebExchangeUtils.GATEWAY_ORIGINAL_REQUEST_URL_ATTR)
                          .stream().findFirst().orElse(null)
                : exchange.getRequest().getURI();
        log.warn("[Gateway Fallback] {} circuit open — original URI: {}", service, originalUri);
    }
}
