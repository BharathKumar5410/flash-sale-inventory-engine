# Flash Sale Inventory Engine

A high-performance backend application built with **Spring Boot** that simulates an enterprise-scale e-commerce flash sale system. The project demonstrates how modern distributed architectures process thousands of concurrent purchase requests while preventing overselling and maintaining inventory consistency.

The application progressively evolves from a traditional database-driven approach into an event-driven architecture using **Redis**, **RabbitMQ**, and **PostgreSQL**.

> **Current Status:** ✅ Phase 3 Complete

---

# Project Objective

Build a highly concurrent inventory engine by progressively improving the architecture.

- ✅ Phase 1 — PostgreSQL Transactional Processing
- ✅ Phase 2 — Redis Atomic Inventory Reservation
- ✅ Phase 3 — RabbitMQ Asynchronous Order Processing

Final architecture:

- Redis for atomic inventory reservation
- RabbitMQ for asynchronous order processing
- PostgreSQL for persistent storage

---

# Tech Stack

| Technology | Version |
|------------|---------|
| Java | 21+ |
| Spring Boot | 3.4.x |
| Spring Data JPA | 3.4.x |
| Spring Data Redis | 3.4.x |
| Spring AMQP | 3.4.x |
| PostgreSQL | 17 |
| Redis | Latest |
| RabbitMQ | 3.13 Management |
| Docker & Docker Compose | Latest |
| Maven | 3.9+ |

---

# Features

## Phase 1

- Product Management API
- Standard Order API
- PostgreSQL Inventory
- Transactional Processing

---

## Phase 2

- Redis Integration
- Atomic Lua Script
- In-Memory Inventory Reservation
- Thread-safe Flash Sale Reservation

---

## Phase 3

- RabbitMQ Integration
- Event-driven Architecture
- Asynchronous Order Processing
- Order Status Tracking
- Retry Mechanism
- Dead Letter Queue (DLQ)
- Saga Compensation
- Idempotent Message Processing
- Database Consistency Validation
- Failure Recovery

---

# Final Architecture

```text
                Client
                   │
                   ▼
          Spring Boot API
                   │
                   ▼
        Redis (Lua Script)
      Atomic Stock Reservation
                   │
      Stock Successfully Reserved
                   │
                   ▼
      Create PENDING Order (DB)
                   │
                   ▼
             RabbitMQ Queue
                   │
        Immediate Response Sent
                   │
                   ▼
         Client Receives RESERVED

──────────────────────────────────────────

        RabbitMQ Consumer

               │
               ▼

      Process Database Order

               │
               ▼

     Update PostgreSQL Inventory

               │
               ▼

      PENDING → SUCCESS
```

---

# Why This Architecture?

Traditional applications directly update the database for every purchase request.

During flash sales this results in:

- Database contention
- Row locking
- High latency
- Reduced throughput

This project separates responsibilities across multiple components.

### Redis

- Inventory reservation
- Atomic stock decrement
- Ultra-low latency

### RabbitMQ

- Background order processing
- Request buffering
- Retry support
- Decoupled architecture

### PostgreSQL

- Persistent storage
- Order history
- Inventory persistence

---

# Request Flow

## Standard Order API

```text
Client

↓

Spring Boot

↓

PostgreSQL

↓

SUCCESS
```

---

## Flash Sale API

```text
Client

↓

Spring Boot

↓

Redis Lua Script

↓

Stock Reserved?

↓

YES

↓

Create PENDING Order

↓

Publish RabbitMQ Event

↓

Return RESERVED

↓

RabbitMQ Consumer

↓

Update PostgreSQL

↓

SUCCESS
```

---

# Reliability Features

## Atomic Inventory Reservation

Redis Lua Script performs:

- Stock validation
- Stock reservation
- Result return

as one atomic operation, preventing race conditions.

---

## Retry Mechanism

RabbitMQ automatically retries failed message processing.

Current configuration:

- Initial retry delay: 2 seconds
- Maximum retries: 3

---

## Dead Letter Queue (DLQ)

Messages that fail all retry attempts are automatically routed to the Dead Letter Queue.

```text
Main Queue

↓

Retry

↓

Retry

↓

Retry

↓

Dead Letter Queue
```

---

## Saga Compensation

If message processing ultimately fails:

- Order status becomes **FAILED**
- Reserved Redis stock is restored
- Failure is logged for investigation

---

## Idempotent Processing

Duplicate RabbitMQ deliveries are safely ignored.

Orders already marked:

- SUCCESS
- FAILED

will never be processed twice.

---

## Defensive Database Validation

Before updating inventory:

- Product existence validated
- Available database stock verified
- Negative inventory prevented

---

## Failure Handling

The application has been tested under infrastructure failures.

### PostgreSQL Failure

- Redis reservation is immediately reverted if the database operation fails before publishing the RabbitMQ message.
- Prevents Redis/PostgreSQL inconsistency.

### RabbitMQ Failure

- Failed publishes restore Redis stock and return an error response.
- Consumer failures trigger retries.
- After retry exhaustion, DLQ compensation restores Redis inventory.

### Redis Failure

- Requests fail immediately.
- No inventory reservation occurs.
- PostgreSQL remains unchanged.

---

# Logging

The project uses profile-specific logging.

### Development Profile

- `logs/dev.log`
- SQL logging enabled
- Hibernate bind parameter logging enabled

### Benchmark Profile

- `logs/benchmark.log`
- SQL logging disabled
- Optimized for load testing

### Console Logs

Separate rolling log files capture console output for each profile.

---

# Project Structure

```text
src
└── main
    ├── java
    │   └── com.ecommerce.inventory
    │       ├── config
    │       ├── controller
    │       ├── dto
    │       ├── model
    │       ├── repository
    │       ├── service
    │       └── InventoryApplication.java
    │
    └── resources
        ├── application.properties
        ├── application-dev.properties
        ├── application-benchmark.properties
        ├── logback-spring.xml
        └── scripts
            └── stock_decrement.lua
```

---

# Prerequisites

Install:

- Java 21+
- Maven 3.9+
- Docker Desktop

---

# Clone Repository

```bash
git clone <repository-url>
cd inventory-engine
```

---

# Start Infrastructure

```bash
docker compose up -d
```

Verify:

```bash
docker ps
```

Running containers:

- PostgreSQL
- Redis
- RabbitMQ

---

# Run Application

Development

```bash
mvn spring-boot:run
```

Benchmark

```bash
mvn spring-boot:run "-Dspring-boot.run.profiles=benchmark"
```

---

# Service Ports

| Service | Port |
|----------|------|
| Spring Boot | 8080 |
| PostgreSQL | 5432 |
| Redis | 6379 |
| RabbitMQ | 5672 |
| RabbitMQ Management | 15672 |

RabbitMQ Dashboard

```
http://localhost:15672
```

Default credentials

```
guest
guest
```

---

# APIs

## Seed Product

```
POST /api/v1/admin/products
```

Stores inventory in:

- PostgreSQL
- Redis

---

## Standard Order

```
POST /api/v1/orders/standard
```

Uses transactional PostgreSQL processing.

---

## Flash Sale Order

```
POST /api/v1/orders/flash-sale
```

Uses:

- Redis
- RabbitMQ
- PostgreSQL

Example

```json
{
  "productId": 1,
  "userId": 101,
  "quantity": 1
}
```

Success

```json
{
  "orderId": 123,
  "status": "RESERVED",
  "message": "Stock successfully reserved"
}
```

Out of Stock

```json
{
  "status": "FAILED",
  "message": "Out of stock"
}
```

---

## Get Order Status

```
GET /api/v1/orders/{orderId}
```

Possible statuses

- PENDING
- SUCCESS
- FAILED

---

# Load Testing

Load testing performed using **Apache JMeter**.

Scenarios covered:

- High concurrency
- Flash sale simulation
- Race condition prevention
- PostgreSQL failure
- Redis failure
- RabbitMQ failure
- Retry mechanism validation
- Dead Letter Queue validation
- Saga compensation validation

Benchmark profile disables SQL logging to maximize throughput.

---

# Build

```bash
mvn clean package
```

Generated artifact

```
target/inventory-engine-0.0.1-SNAPSHOT.jar
```

Run

```bash
java -jar target/inventory-engine-0.0.1-SNAPSHOT.jar
```

---

# Architectural Evolution

| Phase | Primary Bottleneck | Solution |
|--------|--------------------|----------|
| Phase 1 | Database row contention | Transactional Processing |
| Phase 2 | High-frequency inventory updates | Redis + Atomic Lua Script |
| Phase 3 | Database write latency | RabbitMQ + Event-driven Processing |

---

# Future Enhancements

- Transactional Outbox Pattern
- Kafka-based Event Streaming
- Distributed Redis Cluster
- Kubernetes Deployment
- Prometheus & Grafana Monitoring
- OpenTelemetry Distributed Tracing
- API Authentication & Authorization
- Horizontal Scaling
- Circuit Breakers (Resilience4j)

---

# License

Developed for learning, experimentation, and portfolio purposes.

---

# Author

**Bharath Kumar**

Software Developer