# Load test results (actual measured run)

Date: 22 Dec 2026. Tool: k6 v1.4.2, script `load-test/products.js` (product list + search, page size 20, 100 seeded products).

| Metric | Value |
|---|---|
| Virtual users | 20 |
| Duration | 30 s |
| HTTP requests | 8,662 (287.8 req/s) |
| Iterations | 4,331 (each = list + search) |
| Avg latency | 18.02 ms |
| Median latency | 3.85 ms |
| p90 latency | 73.36 ms |
| p95 latency | 87.55 ms |
| Max latency | 370.74 ms |
| Failed requests | 0.00% (0 / 8,662) |
| Checks passed | 100% (8,662 / 8,662) |

## Honest scope of this run
- This measured **product-service alone** (direct port 8082, embedded H2 test profile, JVM heap capped at 512 MB) on a small shared sandbox VM (4 vCPU, ~8 GB RAM, CPU-throttled). It did **not** go through the gateway, PostgreSQL, or Kafka, because outbound Java TCP is intercepted in that sandbox, so the full multi-service stack could not run there.
- The Docker Compose stack was validated with `docker compose config` and the Ansible playbook with `ansible-playbook --syntax-check` in the same environment; a full `docker compose up` run was not possible there (no Docker daemon).
- Treat these numbers as a smoke-level baseline for the read path, not production capacity. Rerun `load-test/products.js` and `load-test/checkout.js` against the Compose stack on your own hardware for representative numbers.
