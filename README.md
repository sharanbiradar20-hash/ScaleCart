# ScaleCart — Scalable E-commerce Backend

A microservices-based e-commerce backend built with Java 21, Spring Boot, PostgreSQL, and Apache Kafka. Customers can sign up, browse/search products, manage a cart, place orders, and track order notifications; admins manage products and inventory. Requirements are defined in [docs/PRD.md](docs/PRD.md).

## Architecture

```mermaid
flowchart LR
  Client --> GW[Gateway :8080]
  GW --> U[user-service :8081] --> UDB[(scalecart_user)]
  GW --> P[product-service :8082] --> PDB[(scalecart_product)]
  GW --> O[order-service :8083] --> ODB[(scalecart_order)]
  GW --> I[inventory-service :8084] --> IDB[(scalecart_inventory)]
  GW --> PAY[payment-service :8085] --> PAYDB[(scalecart_payment)]
  GW --> N[notification-service :8086] --> NDB[(scalecart_notification)]
  GW --> AI[ai-assistant :8087]
  AI -->|REST catalog| P
  O -->|REST| P
  O -.->|OrderCreated / outbox| K{{Kafka}}
  K -.-> I
  K -.-> PAY
  K -.-> O
  K -.-> N
```

### Services

| Service | Port | Responsibility | Database |
|---|---|---|---|
| `gateway` | `8080` | Edge routing and JWT validation | — |
| `user-service` | `8081` | Signup, login, JWT issuance, user profiles | `scalecart_user` |
| `product-service` | `8082` | Product CRUD (admin), paginated list & search | `scalecart_product` |
| `order-service` | `8083` | Shopping cart, checkout, order tracking | `scalecart_order` |
| `inventory-service` | `8084` | Stock management, atomic reservations & releases | `scalecart_inventory` |
| `payment-service` | `8085` | Mock payment processing (`tok_success` / `tok_fail`) | `scalecart_payment` |
| `notification-service` | `8086` | Order status change notification log | `scalecart_notification` |
| `ai-assistant` | `8087` | Optional catalog-only shopping assistant | — |

Each service owns its database and never queries another service's tables directly.

### Order Saga Flow

```text
OrderCreated → StockReserved | StockRejected → PaymentSucceeded | PaymentFailed → OrderConfirmed | OrderCancelled
```

- Producers write events into their local `outbox_events` table inside the same DB transaction as the business write, then a scheduled publisher relays pending events to Kafka.
- Consumers record processed event IDs in `processed_events` to prevent duplicate reservations or double charges.
- Failed messages are retried 3 times and then routed to `<topic>.DLT`.
- Payment failure triggers stock release compensation in `inventory-service`.

## Tech Stack

| Component | Version |
|---|---|
| Java | 21 (Eclipse Temurin 21.0.13.1) |
| Spring Boot | 4.2.1 |
| Spring Cloud | 2026.0.1 |
| Spring AI | 2.1.1 |
| Maven | 3.9.9 (wrapper included) |
| PostgreSQL (runtime) | 18 (`postgres:18-alpine`) |
| Apache Kafka | 4.2.0 |
| JJWT | 0.12.6 |
| springdoc-openapi | 3.2.1 |

## Getting Started

### Run with Docker Compose

Prerequisites: Docker with the Compose plugin.

```bash
cp .env.example .env   # replace every placeholder secret before starting
docker compose up --build
curl http://localhost:8080/actuator/health
```

### Run tests without Docker

Tests use in-memory H2 databases and mocked external ports:

```bash
./mvnw verify
```

### Run an individual service

```bash
./mvnw -pl <service> spring-boot:run
```

Required environment variables per service: `JWT_SECRET` (at least 32 characters), `INTERNAL_API_KEY`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `KAFKA_BOOTSTRAP_SERVERS` (for Kafka-enabled services).

### Server Deployment (Ansible)

See [ansible/README.md](ansible/README.md).

## API Reference

All requests go through the gateway on `http://localhost:8080`.

### Auth & Users

```bash
curl -X POST http://localhost:8080/api/auth/signup \
  -H 'Content-Type: application/json' \
  -d '{"email":"a@example.com","password":"secret123","fullName":"Asha"}'

curl -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"a@example.com","password":"secret123"}'

curl http://localhost:8080/api/users/me \
  -H 'Authorization: Bearer <token>'
```

### Products

Browsing and search are public. Create, update, and delete require an `ADMIN` token. Pagination supports `page`, `size` (max 100), and `sort` (`priceAsc`, `priceDesc`, `name`).

```bash
curl 'http://localhost:8080/api/products?page=0&size=20'
curl 'http://localhost:8080/api/products/search?q=shoes&page=0&size=20'

curl -X POST http://localhost:8080/api/products \
  -H 'Authorization: Bearer <admin-token>' \
  -H 'Content-Type: application/json' \
  -d '{"name":"Blue Shoes","description":"Running shoes","price":1999.00,"category":"fashion"}'
```

### Inventory

```bash
curl -X PUT http://localhost:8080/api/inventory/1 \
  -H 'Authorization: Bearer <admin-token>' \
  -H 'Content-Type: application/json' \
  -d '{"quantity":50}'

curl http://localhost:8080/api/inventory/1 \
  -H 'Authorization: Bearer <token>'
```

### Cart & Orders

Checkout snapshots product prices into the order and returns `PENDING` while the saga completes asynchronously. Mock payment rules: `tok_success` succeeds, `tok_fail` fails (releases stock and cancels the order), any other value returns `400`.

```bash
curl -X POST http://localhost:8080/api/cart/items \
  -H 'Authorization: Bearer <token>' \
  -H 'Content-Type: application/json' \
  -d '{"productId":1,"quantity":2}'

curl http://localhost:8080/api/cart \
  -H 'Authorization: Bearer <token>'

curl -X POST http://localhost:8080/api/orders/checkout \
  -H 'Authorization: Bearer <token>' \
  -H 'Content-Type: application/json' \
  -d '{"paymentToken":"tok_success"}'

curl http://localhost:8080/api/orders \
  -H 'Authorization: Bearer <token>'
```

### Payments & Notifications

```bash
curl http://localhost:8080/api/payments/order/1 \
  -H 'Authorization: Bearer <token>'

curl http://localhost:8080/api/notifications \
  -H 'Authorization: Bearer <token>'
```

### AI Shopping Assistant (Optional)

Answers questions using only product catalog data. Set `AI_ENABLED=true` and `SPRING_AI_OPENAI_API_KEY` to use OpenAI via Spring AI; otherwise, or on any LLM error, it falls back to keyword matching over the catalog or returns an unknown-answer response.

```bash
curl -X POST http://localhost:8080/api/assistant/ask \
  -H 'Authorization: Bearer <token>' \
  -H 'Content-Type: application/json' \
  -d '{"question":"How much is the Widget Pro?"}'
```

## Key Design Decisions

- **Security:** Passwords are BCrypt-hashed. JWT (HS256) signing key comes only from `JWT_SECRET` and startup fails if missing or shorter than 32 characters. Public signup always assigns `CUSTOMER`; `ADMIN` is seeded only when `ADMIN_EMAIL` and `ADMIN_PASSWORD` are set. The gateway validates JWTs at the edge and each service validates them again.
- **Internal calls:** Service-to-service endpoints under `/api/internal/**` require the `X-Internal-Key` header matching `INTERNAL_API_KEY`.
- **Database migrations:** Flyway manages each service's schema while Hibernate runs with `ddl-auto: validate`.
- **Concurrency safety:** Stock reservation uses a single conditional SQL `UPDATE` (`available_quantity >= :qty`) so concurrent orders cannot oversell.
- **Error format:** Errors follow `{timestamp, status, error, message, path}` with optional `fieldErrors` for validation failures.

## Load Testing

See [load-test/README.md](load-test/README.md) and [docs/load-test-results.md](docs/load-test-results.md). The recorded run (20 VUs, 30 s, 287.8 req/s, p95 87.55 ms, 0% errors) measured `product-service` alone against H2 — not the full Compose stack.

## Known Limits

- Order status after checkout is `PENDING` until the saga settles; poll `GET /api/orders/{id}`.
- Single-node PostgreSQL and Kafka in `compose.yml` are for local/portfolio use, not production HA.
- No web/mobile UI, real payments, or real email/SMS delivery (out of scope per PRD).
- Mock payment token travels in the `OrderCreated` event for demo purposes only; real card data must never be placed in events.
- Load test results only reflect the `product-service` read path in a sandbox VM; rerun against the full stack for realistic numbers.
- AI assistant reads only the first 100 catalog products and uses simple keyword matching as fallback.

## Project History

All 8 phases from [docs/PRD.md](docs/PRD.md) were merged via PRs #1–#8.

## AI Assistance

AI assistance was used to write and review code, tests, and documentation for this project according to [docs/PRD.md](docs/PRD.md). Recorded test and load-test outputs reflect actual runs.
