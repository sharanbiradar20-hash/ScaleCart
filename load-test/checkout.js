// k6 load test: authenticated cart + checkout flow through the gateway (write/saga path).
// Requires a seeded customer + product + stock (see README). Checkout returns PENDING; the saga confirms asynchronously.
// Usage: k6 run -e BASE_URL=http://localhost:8080 -e TOKEN=<jwt> -e PRODUCT_ID=1 -e VUS=5 -e DURATION=30s load-test/checkout.js
import http from "k6/http";
import { check, sleep } from "k6";
export const options = {
  vus: Number(__ENV.VUS || 5),
  duration: __ENV.DURATION || "30s",
  thresholds: { http_req_failed: ["rate<0.05"] },
};
const BASE = __ENV.BASE_URL || "http://localhost:8080";
const headers = { Authorization: `Bearer ${__ENV.TOKEN}`, "Content-Type": "application/json" };
export default function () {
  const add = http.post(`${BASE}/api/cart/items`, JSON.stringify({ productId: Number(__ENV.PRODUCT_ID || 1), quantity: 1 }), { headers });
  check(add, { "add to cart 200": (r) => r.status === 200 });
  const checkout = http.post(`${BASE}/api/orders/checkout`, JSON.stringify({ paymentToken: "tok_success" }), { headers });
  check(checkout, { "checkout 201": (r) => r.status === 201 });
  sleep(0.2);
}
