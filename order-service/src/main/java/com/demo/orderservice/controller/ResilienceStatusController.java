package com.demo.orderservice.controller;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Exposes circuit-breaker and retry metrics for demo / debugging.
 * In production you'd rely on /actuator/health and /actuator/metrics instead.
 */
@RestController
@RequestMapping("/api/resilience")
@RequiredArgsConstructor
public class ResilienceStatusController {

    private final CircuitBreakerRegistry circuitBreakerRegistry;
    private final RetryRegistry retryRegistry;

    /** Current state of the "productService" circuit breaker */
    @GetMapping("/circuit-breaker")
    public ResponseEntity<Map<String, Object>> circuitBreakerStatus() {
        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("productService");
        CircuitBreaker.Metrics m = cb.getMetrics();

        return ResponseEntity.ok(Map.of(
                "state",                   cb.getState().name(),
                "failureRate",             m.getFailureRate() + " %",
                "slowCallRate",            m.getSlowCallRate() + " %",
                "bufferedCalls",           m.getNumberOfBufferedCalls(),
                "failedCalls",             m.getNumberOfFailedCalls(),
                "successfulCalls",         m.getNumberOfSuccessfulCalls(),
                "notPermittedCalls",       m.getNumberOfNotPermittedCalls()
        ));
    }

    /** Force the circuit OPEN (useful for testing fallback behaviour) */
    @PostMapping("/circuit-breaker/open")
    public ResponseEntity<String> forceOpen() {
        circuitBreakerRegistry.circuitBreaker("productService").transitionToOpenState();
        return ResponseEntity.ok("Circuit breaker transitioned to OPEN");
    }

    /** Force the circuit CLOSED (reset after testing) */
    @PostMapping("/circuit-breaker/close")
    public ResponseEntity<String> forceClose() {
        circuitBreakerRegistry.circuitBreaker("productService").transitionToClosedState();
        return ResponseEntity.ok("Circuit breaker transitioned to CLOSED");
    }

    /** Retry metrics */
    @GetMapping("/retry")
    public ResponseEntity<Map<String, Object>> retryStatus() {
        Retry retry = retryRegistry.retry("productService");
        Retry.Metrics m = retry.getMetrics();

        return ResponseEntity.ok(Map.of(
                "successfulCallsWithoutRetry",    m.getNumberOfSuccessfulCallsWithoutRetryAttempt(),
                "successfulCallsWithRetry",       m.getNumberOfSuccessfulCallsWithRetryAttempt(),
                "failedCallsWithoutRetry",        m.getNumberOfFailedCallsWithoutRetryAttempt(),
                "failedCallsWithRetry",           m.getNumberOfFailedCallsWithRetryAttempt()
        ));
    }
}
