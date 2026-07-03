# Spring Cloud Demo — API Gateway · Eureka · Feign Client

A minimal but complete microservices demo showing how three Spring Cloud
components work together in a real application.

```
┌─────────────┐      registers      ┌──────────────────┐
│ product-svc │ ──────────────────► │                  │
│  port 8081  │                     │  Eureka Server   │
├─────────────┤      registers      │   port 8761      │
│  order-svc  │ ──────────────────► │                  │
│  port 8082  │                     └──────────────────┘
└──────┬──────┘                              ▲
       │  Feign (lb://product-service)       │ discovers
       │  resolves via Eureka                │
       └──────────────────────────────────►  ┘
                                             ▲
┌────────────────────────────────────────────┴──────┐
│                  API Gateway  :8080               │
│  /products/**  →  product-service                 │
│  /orders/**    →  order-service                   │
│  global request-logging filter                    │
└───────────────────────────────────────────────────┘
         ▲
    HTTP clients
```

## Services

| Service          | Port | Role                                          |
|------------------|------|-----------------------------------------------|
| eureka-server    | 8761 | Service registry — all services register here |
| api-gateway      | 8080 | Single entry point; routes + global filters   |
| product-service  | 8081 | CRUD for products (in-memory)                 |
| order-service    | 8082 | Orders; calls product-service via Feign       |

---

## Prerequisites

- Java 17+
- Maven 3.8+

---

## Running the demo

**Start services in this order** (each in its own terminal):

```bash
# 1. Eureka Server — must be first
cd eureka-server && mvn spring-boot:run

# 2. Product Service
cd product-service && mvn spring-boot:run

# 3. Order Service
cd order-service && mvn spring-boot:run

# 4. API Gateway — after the other services are registered
cd api-gateway && mvn spring-boot:run
```

Or build & run all at once from the root:

```bash
mvn clean package -DskipTests
java -jar eureka-server/target/eureka-server-1.0.0.jar &
java -jar product-service/target/product-service-1.0.0.jar &
java -jar order-service/target/order-service-1.0.0.jar &
java -jar api-gateway/target/api-gateway-1.0.0.jar
```

---

## Try it out

All requests go through the **API Gateway on port 8080**.

### Products (via Gateway → product-service)

```bash
# List all products
curl http://localhost:8080/products

# Get single product
curl http://localhost:8080/products/1

# Create a product
curl -X POST http://localhost:8080/products \
  -H "Content-Type: application/json" \
  -d '{"name":"Keyboard","description":"Mechanical keyboard","price":149.99,"stockQuantity":75}'
```

### Orders (via Gateway → order-service → product-service via Feign)

```bash
# Place an order  ← triggers two Feign calls to product-service internally
curl -X POST http://localhost:8080/orders \
  -H "Content-Type: application/json" \
  -d '{"productId":1,"quantity":2}'

# List orders
curl http://localhost:8080/orders

# List products via order-service proxy (shows Feign in action)
curl http://localhost:8080/orders/products
```

### Direct service URLs (bypassing Gateway)

```bash
curl http://localhost:8081/api/products        # product-service direct
curl http://localhost:8082/api/orders          # order-service direct
```

### Eureka dashboard

Open [http://localhost:8761](http://localhost:8761) in your browser — you
should see `API-Gateway`, `Product-Service`, and `Order-Service` all
registered and UP.

---

## Key concepts demonstrated

### Eureka (Service Discovery)
- `EurekaServerApplication` is annotated `@EnableEurekaServer`
- All other services include `spring-cloud-starter-netflix-eureka-client`
- Each client sets `spring.application.name` — this becomes the service ID in the registry

### API Gateway
- Built on Spring Cloud Gateway (reactive / Netty)
- Routes use `lb://service-name` URIs — resolved via Eureka
- A `GlobalFilter` bean logs every request and response time
- **Circuit breaker filter** on each route forwards to `/fallback/*` when a service is down
- **Retry filter** on GET routes — up to 3 attempts with exponential back-off

### Feign Client (inter-service calls)
- `@FeignClient(name = "product-service", fallbackFactory = ...)` — resolves via Eureka
- `ProductClientFallbackFactory` implements `FallbackFactory<ProductClient>` — receives the actual exception so the fallback can log the root cause

### Circuit Breaker (Resilience4j — order-service)

Call execution chain (outermost → innermost):
```
Retry  →  CircuitBreaker  →  Feign call
```

| Setting | Value |
|---|---|
| Sliding window | Last 10 calls |
| Trip OPEN at | ≥ 50 % failure rate |
| Wait in OPEN state | 10 s |
| Half-open probe calls | 3 |

Annotated directly on service methods:
```java
@Retry(name = "productService", fallbackMethod = "createOrderRetryFallback")
@CircuitBreaker(name = "productService", fallbackMethod = "createOrderFallback")
public Order createOrder(OrderRequest request) { ... }
```

When product-service is unavailable, orders are saved with status `PENDING_RETRY` instead of throwing a 500.

### Retry (Resilience4j — order-service)
- Max 3 attempts (1 original + 2 retries)
- Exponential back-off: 500 ms → 1 s → 2 s
- Retries on `IOException` and `RetryableException`
- Ignores `IllegalArgumentException` (bad input — retrying won't help)

---

## Resilience testing

```bash
# Check circuit breaker state
curl http://localhost:8082/api/resilience/circuit-breaker

# Force circuit OPEN (simulates product-service failure)
curl -X POST http://localhost:8082/api/resilience/circuit-breaker/open

# Try to place an order — fallback returns order with status=PENDING_RETRY
curl -X POST http://localhost:8080/orders \
  -H "Content-Type: application/json" \
  -d '{"productId":1,"quantity":2}'

# Reset circuit
curl -X POST http://localhost:8082/api/resilience/circuit-breaker/close

# View retry metrics
curl http://localhost:8082/api/resilience/retry

# Stop product-service entirely — gateway fallback returns {"fallback":true, status:503}
curl http://localhost:8080/products

# Actuator health shows CB state (CLOSED / OPEN / HALF_OPEN)
curl http://localhost:8082/actuator/health
```
