# Flash Sale Inventory Engine

A high-concurrency backend application built with **Spring Boot** that simulates inventory management for an e-commerce flash sale system.

The project is developed in three phases to demonstrate how a traditional database-driven architecture evolves into a scalable distributed system capable of handling extreme traffic spikes.

> **Current Status:** ✅ Phase 1 Complete

---

# Tech Stack

| Technology | Version |
|------------|---------|
| Java | 21 |
| Spring Boot | 3.4.0 |
| Spring Data JPA | 3.4.0 |
| PostgreSQL | 17 |
| Docker & Docker Compose | Latest |
| Maven | 3.9+ |

---

# Phase 1 Overview

Phase 1 establishes the core backend foundation using PostgreSQL as the only data store.

Every order directly reads and updates inventory inside PostgreSQL using standard Spring Boot transactions.

This provides a functional implementation while intentionally exposing the limitations of a synchronous database-centric architecture under heavy concurrent traffic.

---

# Architecture (Phase 1)

```text
                 Client
                    │
                    ▼
        Spring Boot REST API
                    │
                    ▼
              PostgreSQL
```

---

# Features (Phase 1)

- Product Management API
- Standard Order Placement API
- PostgreSQL Inventory Persistence
- Transactional Order Processing
- Layered Spring Boot Architecture
- Dockerized PostgreSQL Environment
- RESTful API Design
- Baseline Load Testing using Apache JMeter

---

# Project Structure

```text
src
└── main
    ├── java
    │   └── com.ecommerce.inventory
    │       ├── controller
    │       ├── dto
    │       ├── model
    │       ├── repository
    │       ├── service
    │       └── InventoryApplication.java
    │
    └── resources
        └── application.properties
```

---

# Prerequisites

Install the following software before running the project.

- Java 21+
- Maven 3.9+
- Docker Desktop

---

# Clone Repository

```bash
git clone <repository-url>
cd inventory-engine
```

Replace `<repository-url>` after publishing the repository to GitHub.

---

# Start PostgreSQL

```bash
docker compose up -d
```

Verify:

```bash
docker ps
```

---

# Run the Application

```bash
mvn spring-boot:run
```

Application URL

```
http://localhost:8080
```

---

# Stop the Application

Stop Spring Boot

```
Ctrl + C
```

Stop PostgreSQL

```bash
docker compose down
```

---

# Service Ports

| Service | Port |
|---------|------|
| Spring Boot | 8080 |
| PostgreSQL | 5432 |

---

# Database Configuration

| Property | Value |
|----------|-------|
| Host | localhost |
| Port | 5432 |
| Database | inventory_db |
| Username | user |
| Password | password |

---

# REST APIs

## Create Product

Creates a new product in the inventory.

### Endpoint

```http
POST /api/v1/admin/products
```

### Request

```json
{
  "name": "Reebok Shoes",
  "stockCount": 1000
}
```

---

## Place Standard Order

Creates an order using PostgreSQL inventory.

### Endpoint

```http
POST /api/v1/orders/standard
```

### Request

```json
{
  "productId": 1,
  "userId": 101,
  "quantity": 1
}
```

---

# Testing

The application can be tested using:

- Postman
- Apache JMeter

Typical workflow:

1. Start PostgreSQL.
2. Run the Spring Boot application.
3. Create a product.
4. Place orders.
5. Verify product stock and order records in PostgreSQL.

---

# Load Testing

Apache JMeter is used to simulate concurrent users placing orders simultaneously.

The Phase 1 implementation intentionally demonstrates the limitations of relying solely on PostgreSQL for inventory management under high concurrency.

Observed behavior during stress testing:

- Database contention increases.
- Inventory updates become inconsistent due to concurrent read-modify-write operations.
- Lost Update problems occur.
- System throughput decreases as concurrency increases.

These observations motivate the architectural improvements introduced in Phase 2.

---

# Build

Create the executable JAR.

```bash
mvn clean package
```

Generated artifact:

```
target/inventory-engine-0.0.1-SNAPSHOT.jar
```

Run:

```bash
java -jar target/inventory-engine-0.0.1-SNAPSHOT.jar
```

---

# Current Limitations (Phase 1)

- Inventory updates rely entirely on PostgreSQL transactions.
- Concurrent requests may cause Lost Update problems during stock deduction.
- PostgreSQL becomes the primary bottleneck under heavy traffic.
- Inventory reservation is synchronous and database-dependent.
- No in-memory inventory management.
- No atomic stock reservation.
- No asynchronous order processing.

---

# Project Roadmap

## ✅ Phase 1 — Core Foundation

- Spring Boot Project Setup
- PostgreSQL Integration
- Dockerized PostgreSQL
- Product Management API
- Standard Order Placement API
- Transactional Inventory Updates
- Baseline Load Testing

---

## ⏳ Phase 2 — Redis Shield & Concurrency Control

Introduce Redis as the first point of contact for inventory operations.

Goals:

- Redis Integration
- RedisTemplate Configuration
- Atomic Lua Script
- In-Memory Inventory Reservation
- Redis-backed Order API
- Synchronize Product Inventory between PostgreSQL and Redis

Expected Outcome:

- Eliminate Lost Update problems.
- Prevent overselling.
- Significantly reduce response time.
- Protect PostgreSQL from high request volumes.

---

## ⏳ Phase 3 — Asynchronous Queue

Introduce RabbitMQ to decouple inventory reservation from database persistence.

Goals:

- RabbitMQ Integration
- OrderPlacedEvent Publishing
- Background Order Processing
- Asynchronous PostgreSQL Updates
- Order Status Tracking API

Expected Outcome:

- Lightning-fast API responses.
- Reliable asynchronous database writes.
- Enterprise-grade event-driven architecture.

---

# Architectural Evolution

| Phase | Primary Bottleneck | Solution |
|---------|--------------------|----------|
| Phase 1 | PostgreSQL row-level contention | Baseline synchronous processing |
| Phase 2 | High-frequency inventory updates | Redis + Atomic Lua Scripts |
| Phase 3 | Database write latency | RabbitMQ + Asynchronous Processing |

---

# Author

**Bharath Kumar**

Software Developer