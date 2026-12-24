# Load test results (actual measured runs)

Date: 24 Dec 2026. Tool: `grafana/k6` running against the full Docker Compose stack (`gateway` on `:8080` -> Spring Boot services -> PostgreSQL 18 + Kafka 4.2, 100 seeded products).

## 1. Read path (`load-test/products.js` — list + search, page size 20)

| Metric | Value |
|---|---|
| Virtual users | 20 |
| Duration | 30 s |
| HTTP requests | 10,092 (334.96 req/s) |
| Iterations | 5,046 (each = list + search) |
| Avg latency | 9.01 ms |
| Median latency | 6.15 ms |
| p90 latency | 13.82 ms |
| p95 latency | 21.45 ms |
| Max latency | 184.9 ms |
| Failed requests | 0.00% (0 / 10,092) |
| Checks passed | 100.00% (10,092 / 10,092) |

## 2. Write path (`load-test/checkout.js` — cart add + checkout, per-VU customer accounts)

| Metric | Value |
|---|---|
| Virtual users | 5 |
| Duration | 30 s |
| HTTP requests | 1,111 (36.41 req/s; includes 5 setup signups) |
| Iterations | 553 (each = add to cart + checkout) |
| Avg latency | 35.25 ms |
| Median latency | 26.78 ms |
| p90 latency | 43.52 ms |
| p95 latency | 54.78 ms |
| Max latency | 1.1 s |
| Failed requests | 0.00% (0 / 1,111) |
| Checks passed | 100.00% (1,106 / 1,106) |

## Scope notes
- Both runs hit the live gateway (`http://gateway:8080` on the Compose network) with real PostgreSQL 18 databases and Kafka 4.2 running locally on Docker Desktop (Windows/WSL2).
- `checkout.js` measures the synchronous HTTP checkout path (`PENDING` order + transactional outbox insert); asynchronous saga completion via Kafka runs afterward via the outbox poller.
