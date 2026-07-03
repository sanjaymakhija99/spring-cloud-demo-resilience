package com.demo.apigateway.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import reactor.core.publisher.Mono;

/**
 * Global filter that logs every request passing through the gateway.
 */
@Slf4j
@Configuration
public class GatewayConfig {

    @Bean
    @Order(-1)
    public GlobalFilter requestLoggingFilter() {
        return (exchange, chain) -> {
            String path   = exchange.getRequest().getURI().getPath();
            String method = exchange.getRequest().getMethod().name();
            log.info("[Gateway] → {} {}", method, path);

            long start = System.currentTimeMillis();
            return chain.filter(exchange).then(Mono.fromRunnable(() -> {
                long elapsed = System.currentTimeMillis() - start;
                int  status  = exchange.getResponse().getStatusCode() != null
                        ? exchange.getResponse().getStatusCode().value() : 0;
                log.info("[Gateway] ← {} {} | status={} | {}ms", method, path, status, elapsed);
            }));
        };
    }
}
