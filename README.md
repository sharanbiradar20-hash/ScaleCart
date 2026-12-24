# ScaleCart

ScaleCart is my backend portfolio project for an e-commerce platform built with **Java 21, Spring Boot, PostgreSQL, and Apache Kafka**.

The idea was to build something I can actually walk through in an interview: a user can sign up, browse and search products, add items to a cart, place an order, and see status updates as inventory reservation and mock payment run asynchronously behind the scenes. There's no frontend, no real payment gateway, and no email/SMS provider — those are intentionally out of scope (see [docs/PRD.md](docs/PRD.md)).

## How it's put together

Everything enters through the API gateway on port `8080`. Behind it, the app is split into small services, and each service owns its own PostgreSQL database (no shared tables):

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

- **gateway (`8080`)** — single entry point, routes requests and checks JWTs at the edge.
- **user-service (`8081`)** — signup, login, JWT creation, and profile lookup (`scalecart_user`).
- **product-service (`8082`)** — public product listing/search with pagination, admin-only create/update/delete (`scalecart_product`).
- **order-service (`8083`)** — shopping cart, checkout, and order tracking (`scalecart_order`).
- **inventory-service (`8084`)** — stock tracking and reservation/release logic (`scalecart_inventory`).
- **payment-service (`8085`)** — mock payment handling using test tokens `tok_success` and `tok_fail` (`scalecart_payment`).
- **notification-service (`8086`)** — logs notifications when an order's status changes (`scalecart_notification`).
- **ai-assistant (`8087`)** — optional Q&A endpoint that only answers from the product catalog (falls back to keyword matching if no OpenAI key is configured).

## What happens when you place an order

Instead of calling every service synchronously during checkout, orders move through a Kafka saga:

`OrderCreated → StockReserved | StockRejected → PaymentSucceeded | PaymentFailed → OrderConfirmed | OrderCancelled`

- **Outbox pattern:** Services save the outgoing event in their own `outbox_events` table in the same database transaction as the order/stock/payment change. A background publisher sends pending events to Kafka so nothing gets lost if a service stops mid-request.
- **Idempotency:** Consumers keep track of processed event IDs in `processed_events` so duplicate deliveries don't reserve stock or charge an order twice.
- **Retries & DLT:** If a message keeps failing, it's retried 3 times and then moved to `<topic>.DLT` so it doesn't block the rest of the queue.
- **Compensation:** If payment fails after stock was reserved, `inventory-service` listens for `PaymentFailed` and releases the stock back.

## Stack & versions

- Java 21 (Eclipse Temurin 21.0.13.1)
- Spring Boot 4.2.1
- Spring Cloud 2026.0.1
- Spring AI 2.1.1
- Maven 3.9.9 (wrapper included)
- PostgreSQL 18 (`postgres:18-alpine`)
- Apache Kafka 4.2.0
- JJWT 0.12.6
- springdoc-openapi 3.2.1

## Running it

### With Docker Compose

You'll need Docker with the Compose plugin:

```bash
cp .env.example .env
# open .env and replace the placeholder secrets before running
docker compose up --build
```

Check that the gateway is up:

```bash
curl http://localhost:8080/actuator/health
```

### Tests (no Docker needed)

The unit and integration tests run against in-memory H2 databases with external calls mocked:

```bash
./mvnw verify
```

### Running a single service

```bash
./mvnw -pl <service> spring-boot:run
```

Make sure `JWT_SECRET` (at least 32 chars), `INTERNAL_API_KEY`, `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` are set, plus `KAFKA_BOOTSTRAP_SERVERS` for the Kafka-based services (`order`, `inventory`, `payment`, `notification`).

### Deploying with Ansible

Setup steps for deploying to an Ubuntu server are in [ansible/README.md](ansible/README.md).

## Trying the API

All calls go through `http://localhost:8080`.

**Sign up & log in**

```bash
curl -X POST http://localhost:8080/api/auth/signup \
  -H 'Content-Type: application/json' \
  -d '{"email":"asha@example.com","password":"secret123","fullName":"Asha"}'

curl -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"asha@example.com","password":"secret123"}'

curl http://localhost:8080/api/users/me \
  -H 'Authorization: Bearer <token>'
```

**Browse, search, and manage products**

Listing and search are public (`page`, `size` up to 100, `sort` = `priceAsc`, `priceDesc`, or `name`). Creating, updating, or deleting requires an `ADMIN` account (seeded only when `ADMIN_EMAIL` and `ADMIN_PASSWORD` are set).

```bash
curl 'http://localhost:8080/api/products?page=0&size=20'
curl 'http://localhost:8080/api/products/search?q=shoes&page=0&size=20'

curl -X POST http://localhost:8080/api/products \
  -H 'Authorization: Bearer <admin-token>' \
  -H 'Content-Type: application/json' \
  -d '{"name":"Blue Shoes","description":"Running shoes","price":1999.00,"category":"fashion"}'
```

**Set and check stock**

```bash
curl -X PUT http://localhost:8080/api/inventory/1 \
  -H 'Authorization: Bearer <admin-token>' \
  -H 'Content-Type: application/json' \
  -d '{"quantity":50}'

curl http://localhost:8080/api/inventory/1 \
  -H 'Authorization: Bearer <token>'
```

**Cart & checkout**

Checkout snapshots prices into the order and immediately returns `PENDING` while Kafka finishes the flow. Use `tok_success` for a successful mock charge or `tok_fail` to test cancellation and stock release (anything else returns `400`).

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

**Payments & notifications**

```bash
curl http://localhost:8080/api/payments/order/1 \
  -H 'Authorization: Bearer <token>'

curl http://localhost:8080/api/notifications \
  -H 'Authorization: Bearer <token>'
```

**Optional AI assistant**

If you set `AI_ENABLED=true` and provide a valid `SPRING_AI_OPENAI_API_KEY`, it uses OpenAI through Spring AI with a catalog-only prompt. Without a key (or if the LLM call fails), it falls back to basic keyword matching against the catalog and says it doesn't know when nothing matches.

```bash
curl -X POST http://localhost:8080/api/assistant/ask \
  -H 'Authorization: Bearer <token>' \
  -H 'Content-Type: application/json' \
  -d '{"question":"How much is the Widget Pro?"}'
```

## Design choices worth noting

- **No silent weak secrets:** Passwords are BCrypt-hashed. `JWT_SECRET` comes strictly from the environment and services refuse to start if it's missing or shorter than 32 characters.
- **Public signup is always `CUSTOMER`:** You can't pass a role field to become an admin; the admin account is only seeded from `ADMIN_EMAIL` / `ADMIN_PASSWORD`.
- **Defense in depth:** Both the gateway and each individual service validate the JWT, and internal endpoints under `/api/internal/**` require the shared `X-Internal-Key` header.
- **Atomic stock updates:** Stock is decremented in a single conditional SQL `UPDATE` (`available_quantity >= :qty`) so two concurrent orders can't oversell the last item.
- **Predictable errors & schemas:** Flyway owns database migrations (`ddl-auto: validate`), and API errors share the `{timestamp, status, error, message, path}` structure (with `fieldErrors` on validation failures).

## Load testing

k6 scripts are in [load-test/](load-test/README.md) and the recorded output is in [docs/load-test-results.md](docs/load-test-results.md).

Running against the full Docker Compose stack (gateway + PostgreSQL 18 + Kafka 4.2):
- **Product read path (`products.js`, 20 VUs, 30 s):** 10,092 requests (334.96 req/s), p95 21.45 ms, 0.00% errors.
- **Cart & checkout write path (`checkout.js`, 5 VUs, 30 s):** 553 checkouts (36.41 req/s), p95 54.78 ms, 0.00% errors.

## Known limits

- Checkout returns `PENDING`; you poll `GET /api/orders/{id}` to see it settle to `CONFIRMED` or `CANCELLED`.
- Compose runs single-node PostgreSQL and Kafka, which is fine for local demos but not high availability.
- The mock payment token travels inside the `OrderCreated` event just for this demo — real card data should obviously never go into events.
- The AI assistant only loads the first 100 products and uses simple keyword matching as its fallback.
- No frontend, real payments, or real email/SMS notifications.

---

*Built iteratively following [docs/PRD.md](docs/PRD.md) (PRs #1–#8). I used AI assistance along the way for writing and reviewing code, tests, and docs; recorded test and load-test numbers come from actual runs.*
