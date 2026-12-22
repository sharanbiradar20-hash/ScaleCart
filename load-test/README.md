# Load tests (k6)

Seed data first (admin creates products + stock), then:

```bash
k6 run -e BASE_URL=http://localhost:8080 -e VUS=20 -e DURATION=30s load-test/products.js
k6 run -e BASE_URL=http://localhost:8080 -e PRODUCT_ID=1 -e VUS=5 -e DURATION=30s load-test/checkout.js
```

`checkout.js` automatically signs up one dedicated customer account per virtual user so concurrent checkouts never race on the same cart. You can also pass `-e TOKENS=<jwt1>,<jwt2>` to reuse pre-created accounts (at least one per VU).

Actual measured results from the author's run are in `docs/load-test-results.md`. Numbers depend heavily on hardware — rerun on your machine instead of trusting them blindly.
