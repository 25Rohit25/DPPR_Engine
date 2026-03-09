# DPPR Engine

A robust, microservices-based Digital Payment Processing & Reconciliation (DPPR) Engine built with Spring Boot 3. It utilizes event-driven architecture with Kafka for asynchronous processing, Redis for idempotency and velocity tracking, and PostgreSQL with double-entry ledger bookkeeping.

## Architecture

```text
       +-------------------+       +-------------------+       +-------------------+
       |                   |       |                   |       |                   |
-----> |  Payment Service  | ----> | transaction.topic | ----> |  Ledger Service   |
 HTTP  | (Idempotency, DB) | Kafka |                   | Kafka | (Double-Entry Bookkeeping)
       |                   |       |                   |       |                   |
       +---------+---------+       +-------------------+       +---------+---------+
                 |
                 v
       +-------------------+                                   +-------------------+
       |                   |                                   |                   |
       |  Fraud Detection  |                                   |  Reconciliation   |
       |  (Velocity, Risk) |                                   |  (Hourly checks)  |
       |                   |                                   |                   |
       +-------------------+                                   +-------------------+
                 ^                                                       ^
                 |                                                       |
                 +-----------------------+-------------------------------+
                                         |
                                  +------+------+
                                  | PostgreSQL |
                                  |  (Storage) |
                                  +-------------+
```

## Prerequisites

- **Java 17** (or Eclipse Temurin 17)
- **Docker** & **Docker Compose**
- **Maven** 3.8+

## Quick Start

1. Start all infrastructure components and microservices with Docker Compose:

```bash
docker compose up -d --build
```

2. The services will bind to the following ports:

- **Payment Service**: 8081
- **Transaction Processor**: 8082
- **Ledger Service**: 8083
- **Reconciliation Service**: 8084

3. Wait 30-60 seconds for PostgreSQL, Zookeeper, and Kafka to become healthy before the microservices fully initialize.

## Monitoring URLs

Full observability is available using Micrometer metrics formatted for Prometheus and displayed on Grafana.

- **Prometheus**: http://localhost:9090
- **Grafana**: http://localhost:3000 (Default login: `admin` / `admin`)
- **Swagger UI**: http://localhost:8081/swagger-ui.html (Available on any service port)

## API Endpoints

| Method | Endpoint                         | Description                                      | Auth Required |
| ------ | -------------------------------- | ------------------------------------------------ | ------------- |
| POST   | `/api/v1/auth/login`             | Obtain a JWT token                               | No            |
| POST   | `/api/v1/auth/register`          | Register a new user                              | No            |
| POST   | `/api/v1/payments`               | Submit a new payment with idempotency key        | Yes (USER)    |
| GET    | `/api/v1/payments/{id}`          | Get payment details by ID                        | Yes (USER)    |
| GET    | `/api/v1/ledger/{id}`            | Fetch dual-entry ledger rows by Transaction ID   | Yes (USER)    |
| GET    | `/api/v1/reconciliation/reports` | Get recent hourly reconciliation anomaly reports | Yes (ADMIN)   |
| POST   | `/api/v1/reconciliation/run`     | Manually trigger reconciliation job              | Yes (ADMIN)   |
| GET    | `/api/v1/fraud/flags`            | Fetch transactions blocked by Fraud Engine       | Yes (ADMIN)   |

## Environment Variables Reference

Defined in the root `.env` file:

- `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` - PostgreSQL credentials
- `REDIS_HOST`, `REDIS_PORT` - Redis endpoints
- `KAFKA_BOOTSTRAP_SERVERS` - Kafka broker mapping
- `JWT_SECRET` - HMAC-SHA256 signature key for Auth
- `PAYMENT_PORT`, `TRANSACTION_PORT`, `LEDGER_PORT`, `RECONCILIATION_PORT` - Microservice web ports

## Testing

To run the entire unit and integration test suite (using Testcontainers for isolated Postgres/Redis/Kafka instances):

```bash
mvn clean test
```

To run the k6 load profile:

```bash
k6 run load-test.js
```
