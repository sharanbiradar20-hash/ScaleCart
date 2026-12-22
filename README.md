# ScaleCart — Scalable E-commerce Platform (Backend)

A fresher backend portfolio project: customers sign up, browse products, manage a cart, place orders and receive status updates; admins manage products and stock. Built phase by phase strictly from [docs/PRD.md](docs/PRD.md). AI assistance was used to build this project (see "AI assistance" below).

## Phase status
| Phase | Work | Status |
|---|---|---|
| 1 | Project setup, user service, JWT | Done — [PR #1](https://github.com/sharanbiradar20-hash/ScaleCart/pull/1) |
| 2 | Products and search | Done — [PR #2](https://github.com/sharanbiradar20-hash/ScaleCart/pull/2) |
| 3 | Cart and orders | Done — [PR #3](https://github.com/sharanbiradar20-hash/ScaleCart/pull/3) |
| 4 | Inventory and mock payment | Done — [PR #4](https://github.com/sharanbiradar20-hash/ScaleCart/pull/4) |
| 5 | Split into services, gateway | Done — [PR #5](https://github.com/sharanbiradar20-hash/ScaleCart/pull/5) |
| 6 | Kafka, saga, outbox, notifications | Done — [PR #6](https://github.com/sharanbiradar20-hash/ScaleCart/pull/6) |
| 7 | Docker Compose, Ansible, load test | Done — [PR #7](https://github.com/sharanbiradar20-hash/ScaleCart/pull/7) |
| 8 | Optional AI assistant | Done — [PR #8](https://github.com/sharanbiradar20-hash/ScaleCart/pull/8) |

## Versions (verified 22 Dec 2026 from start.spring.io)
| Component | Version |
|---|---|
| Java | 21 (Eclipse Temurin 21.0.13.1) |
| Spring Boot | 4.2.1 |
| Spring Cloud | 2026.0.1 |
| Spring AI | 2.1.1 (Phase 8) |
| Maven | 3.9.9 (wrapper included) |
| PostgreSQL (runtime) | 18 (postgres:18-alpine) |
| Apache Kafka | 4.2.0 (Phase 6/7) |
| JJWT | 0.12.6 |
| springdoc-openapi | 3.2.1 |


## API examples
```bash
curl -X POST localhost:8080/api/auth/signup -H 'Content-Type: application/json' -d '{"email":"a@example.com","password":"secret123","fullName":"Asha"}'
curl -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' -d '{"email":"a@example.com","password":"secret123"}'
curl localhost:8080/api/users/me -H 'Authorization: Bearer <token>'
```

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

## Design decisions (Phase 1)
- Passwords are BCrypt-hashed; JWT (HS256) secret comes only from `JWT_SECRET` env var and startup fails if it is missing/short.
- Public signup always creates a CUSTOMER. An ADMIN is seeded only when `ADMIN_EMAIL`/`ADMIN_PASSWORD` env vars are set.
- Every error uses one format: `{timestamp,status,error,message,path}` (+ `fieldErrors` for validation).
- Flyway owns the schema; JPA runs with `ddl-auto: validate`.

## Products API (Phase 2)
Browsing and search are public; create/update/delete need an ADMIN token. List and search are paginated (`page`, `size` max 100, `sort`=priceAsc|priceDesc|name).
```bash
curl 'localhost:8080/api/products?page=0&size=20'
curl 'localhost:8080/api/products/search?q=shoes&page=0&size=20'
curl -X POST localhost:8080/api/products -H 'Authorization: Bearer <admin-token>' -H 'Content-Type: application/json' -d '{"name":"Blue Shoes","description":"Running shoes","price":1999.00,"category":"fashion"}'
```

## Known limits
- Order status after checkout is PENDING until the saga confirms or cancels it — poll GET /api/orders/{id}.
- Single-node Kafka and PostgreSQL in Compose are for local/portfolio use, not production HA. No real payments, email/SMS, or UI (per PRD scope).
- Mock payment token travels in the OrderCreated event for this portfolio mock only; real card data must never be put in events.
- The load-test numbers are a product-service read-path baseline from a small sandbox VM, not full-stack capacity (see docs/load-test-results.md for exact scope).
- AI assistant answers are limited to the first 100 catalog products and keyword fallback is simple matching, not semantic search.

## Run everything with Docker Compose (Phase 7)
Prerequisites: Docker with the Compose plugin.
```bash
cp .env.example .env   # edit every secret in .env
docker compose up --build
curl localhost:8080/actuator/health
# sign up, log in as admin (ADMIN_EMAIL/ADMIN_PASSWORD from .env), create a product + stock, then shop:
curl -X POST localhost:8080/api/auth/signup -H 'Content-Type: application/json' -d '{"email":"a@example.com","password":"secret123","fullName":"Asha"}'
curl 'localhost:8080/api/products?page=0&size=20'
```
Tests without Docker: `./mvnw verify` (H2 + mocked ports; no Kafka/PostgreSQL needed).
Deployment to a server: see `ansible/README.md`. Load tests: see `load-test/README.md`; actual measured run (20 VUs, 30 s, 287.8 req/s, p95 87.55 ms, 0% errors, product-service read path — scope stated honestly) in `docs/load-test-results.md`.

## Kafka saga, outbox, notifications (Phase 6)
Flow: `OrderCreated -> StockReserved|StockRejected -> PaymentSucceeded|PaymentFailed -> order CONFIRMED|CANCELLED`. Payment failure releases reserved stock (compensation). Every producer writes its event to a transactional outbox table in the same DB transaction as the business change; a poller publishes to Kafka, so events are not lost if a service stops in between. Every consumer records the event ID in `processed_events`, so duplicate deliveries never reserve stock or charge twice. Failed messages retry 3 times, then go to `<topic>.DLT`. Notifications are logged from order status events. Set `KAFKA_BOOTSTRAP_SERVERS` (default localhost:9092).

## Microservices (Phase 5)
Gateway on :8080 routes to user :8081, product :8082, order :8083, inventory :8084, payment :8085, notification :8086. Each service owns its database (`scalecart_user`, `scalecart_product`, `scalecart_order`, `scalecart_inventory`, `scalecart_payment`, `scalecart_notification`) and never reads another service's tables. The gateway validates JWTs at the edge and each service validates again. Service-to-service calls use `/api/internal/**` with an `X-Internal-Key` header from `INTERNAL_API_KEY`. Run each service with `./mvnw -pl <service> spring-boot:run` (set `JWT_SECRET`, `INTERNAL_API_KEY`, and `DB_URL`/`DB_USERNAME`/`DB_PASSWORD` per service).

## Inventory, payment, notifications (Phase 4)
Mock payment rule: `tok_success` succeeds, `tok_fail` fails (order CANCELLED, stock released), any other token is a 400. Stock is reserved with one atomic conditional UPDATE, so concurrent orders can never oversell. A notification row is logged on every order status change.
```bash
curl -X PUT localhost:8080/api/inventory/1 -H 'Authorization: Bearer <admin-token>' -H 'Content-Type: application/json' -d '{"quantity":50}'
curl localhost:8080/api/inventory/1 -H 'Authorization: Bearer <token>'
curl localhost:8080/api/notifications -H 'Authorization: Bearer <token>'
```

## Cart and orders API (Phase 3)
All endpoints need a customer token. Prices are snapshotted into the order at checkout.
```bash
curl -X POST localhost:8080/api/cart/items -H 'Authorization: Bearer <token>' -H 'Content-Type: application/json' -d '{"productId":1,"quantity":2}'
curl localhost:8080/api/cart -H 'Authorization: Bearer <token>'
curl -X POST localhost:8080/api/orders/checkout -H 'Authorization: Bearer <token>' -H 'Content-Type: application/json' -d '{"paymentToken":"tok_success"}'
curl localhost:8080/api/orders -H 'Authorization: Bearer <token>'
```

## AI shopping assistant (Phase 8, optional)
`POST /api/assistant/ask {"question":"..."}` (authenticated) answers only from the product catalog. With `AI_ENABLED=true` and a real `SPRING_AI_OPENAI_API_KEY` it uses Spring AI (OpenAI) with a catalog-only system prompt; with no key, on any LLM error, or for questions the catalog cannot answer, it falls back to keyword matching over the catalog or replies that it doesn't know. It never invents products or prices.
```bash
curl -X POST localhost:8080/api/assistant/ask -H 'Authorization: Bearer <token>' -H 'Content-Type: application/json' -d '{"question":"How much is the Widget Pro?"}'
```

## AI assistance
AI assistance (Muse) was used to write code, tests and docs for this project, phase by phase from the PRD in docs/PRD.md. All test and load-test results recorded here are real outputs from running the code.
