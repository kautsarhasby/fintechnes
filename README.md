# Payment Engine — High-Concurrency Installment Payment Service

A backend payment processing engine built with **Java & Spring Boot**, designed to handle high-concurrency installment payments safely while maintaining low API latency (~100 ms). The system prevents double-charging, eliminates race conditions on contract balances, protects against IDOR vulnerabilities, and offloads receipt generation asynchronously.

---

## Architecture & Core Engineering Decisions

```text
[Client / API]
      │
      ▼  POST /api/payment/pay (JWT + X-Idempotency-Key)
┌─────────────────────────────────────────────────────────────┐
│                    Spring Boot Application                  │
│                                                             │
│  1. Redis SETNX Lock ────► Rejects duplicate keys (< 1 ms)  │
│  2. PostgreSQL Lock  ────► Pessimistic lock on contract row │
│  3. @CacheEvict      ────► Invalidates stale contract cache │
│  4. RabbitMQ Publish ────► Offloads digital receipt event   │
└─────────────────────────────────────────────────────────────┘
      │                                     │
      ▼ (ACID Transaction)                  ▼ (Async Queue)
┌───────────────┐                   ┌─────────────────────────┐
│  PostgreSQL   │                   │        RabbitMQ         │
│  (Balances &  │                   │  payment.receipt.queue  │
│ Transactions) │                   └───────────┬─────────────┘
└───────────────┘                               │
                                                ▼
                                    ┌─────────────────────────┐
                                    │ PaymentReceiptConsumer  │
                                    │ (Background Worker)     │
                                    └─────────────────────────┘
```

### Why These Technologies Were Chosen

| Challenge | Solution | Implementation |
| :--- | :--- | :--- |
| **Duplicate Payments / Network Retries** | Distributed Idempotency Lock | Uses Redis `setIfAbsent` (`SETNX`) with a 24-hour TTL to block duplicate requests in `< 1 ms` before hitting the database. |
| **Balance Race Conditions** | Pessimistic Locking | Locks the target contract row in PostgreSQL (`findByIdWithLock`) during payment execution so concurrent updates cannot corrupt `remainingBalance`. |
| **Slow Receipt / Notification I/O** | Asynchronous Event-Driven Worker | Publishes payment events to RabbitMQ (`payment.receipt.queue`) so the HTTP endpoint returns `200 OK` in `~100 ms` while `PaymentReceiptConsumer` processes receipts in the background. |
| **Read Latency & Stale Data** | Role-Scoped Caching & Invalidation | Caches contract details in Redis (`@Cacheable`) scoped by `contractNumber`, `username`, and `role` to prevent cache-level IDOR, and clears cache via `@CacheEvict` upon payment. |
| **Unauthorized Contract Access** | Ownership & Role Enforcement | Validates JWT identity and enforces ownership checks (`ADMIN_FINANCE` or contract owner) on both read and payment endpoints. |

---

## Tech Stack

* **Language & Framework:** Java, Spring Boot (Spring Web, Spring Security, Spring Data JPA, Spring AMQP, Spring Cache)
* **Database:** PostgreSQL
* **In-Memory Store & Cache:** Redis
* **Message Broker:** RabbitMQ
* **Testing:** JUnit 5, `ExecutorService`, `CountDownLatch`
* **Containerization:** Docker & Docker Compose

---

## Getting Started

### Prerequisites
* Java 17+ (or Java 21)
* Maven
* Docker & Docker Compose

### 1. Start Infrastructure Services
Run PostgreSQL, Redis, and RabbitMQ using Docker Compose:
```bash
docker compose up -d
```

### 2. Configure Environment / Application Properties
Ensure `src/main/resources/application.properties` (or `application.yml`) matches your local Docker container credentials for PostgreSQL, Redis, and RabbitMQ (`localhost:5672`, management UI at `http://localhost:15672`).

### 3. Run the Application
```bash
./mvnw spring-boot:run
```

---

## API Endpoints

| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/login` | Public | Authenticate user and receive JWT token. |
| `GET` | `/api/contracts/{contractNumber}` | Bearer JWT | Retrieve contract summary and installment schedule (cached in Redis with IDOR protection). |
| `POST` | `/api/payment/pay` | Bearer JWT | Process an installment payment with `idempotencyKey`, pessimistic DB lock, and async receipt event. |

### Sample Payment Request
```json
{
  "idempotencyKey": "PAY-2026-0001-INST3",
  "contractNumber": "MBF-2026-0001",
  "installmentNumber": 3
}
```

### Sample Payment Response (`200 OK` — ~100 ms)
```json
{
  "idempotencyKey": "PAY-2026-0001-INST3",
  "username": "customer1",
  "contractNumber": "MBF-2026-0001",
  "installmentNumber": 3,
  "amountPaid": 1000000.00,
  "remainingBalance": 2000000.00,
  "contractStatus": "ACTIVE",
  "status": "SUCCESS"
}
```

---

## Verification & Concurrency Testing

### 1. 10-Thread Concurrent Idempotency Test (JUnit 5)
To verify resistance against simultaneous duplicate requests, `PaymentConcurrencyTest` uses `ExecutorService` and `CountDownLatch` to fire **10 concurrent threads** at the exact same millisecond using the same `idempotencyKey`:

```bash
./mvnw test -Dtest=PaymentConcurrencyTest
```

**Observed Output:**
```text
Hasil 10 Thread: [ALREADY_PROCESSED, ALREADY_PROCESSED, ALREADY_PROCESSED, ALREADY_PROCESSED, ALREADY_PROCESSED, ALREADY_PROCESSED, ALREADY_PROCESSED, ALREADY_PROCESSED, ALREADY_PROCESSED, SUCCESS]
Saldo Awal: 3000000.00 | Saldo Akhir: 2000000.00
```
* **1 request** succeeds (`SUCCESS`) and deducts the balance once.
* **9 requests** are intercepted by Redis (`ALREADY_PROCESSED`) without touching PostgreSQL or RabbitMQ.

### 2. Asynchronous Worker Verification (RabbitMQ)
When simulating a 3-second receipt generation delay inside `PaymentReceiptConsumer`, the HTTP response remains at **~100 ms**, while the RabbitMQ Management Dashboard confirms decoupled execution between `Publish` and `Consumer ack` timestamps.

![RabbitMQ Async Proof](docs/rabbitmq-async-proof.png)