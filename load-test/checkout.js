// k6 load test: authenticated cart + checkout flow through the gateway (write/saga path).
// Requires a seeded product + stock. Each VU uses its own customer account/cart so concurrent checkouts never race.
//
// Usage (auto-creates one test customer per VU):
//   k6 run -e BASE_URL=http://localhost:8080 -e PRODUCT_ID=1 -e VUS=5 -e DURATION=30s load-test/checkout.js
// Or pass pre-created tokens (comma-separated, at least one per VU):
//   k6 run -e BASE_URL=http://localhost:8080 -e TOKENS=<jwt1>,<jwt2> -e PRODUCT_ID=1 -e VUS=2 -e DURATION=30s load-test/checkout.js
import http from "k6/http";
import { check, sleep } from "k6";

const VUS = Number(__ENV.VUS || 5);
const BASE = __ENV.BASE_URL || "http://localhost:8080";
const PRODUCT_ID = Number(__ENV.PRODUCT_ID || 1);

export const options = {
  vus: VUS,
  duration: __ENV.DURATION || "30s",
  thresholds: { http_req_failed: ["rate<0.05"] },
};

export function setup() {
  if (__ENV.TOKENS) {
    const tokens = __ENV.TOKENS.split(",").map((t) => t.trim()).filter(Boolean);
    if (tokens.length < VUS) {
      throw new Error(`TOKENS provided ${tokens.length} token(s), but VUS=${VUS}; supply at least one token per VU.`);
    }
    return { tokens };
  }
  if (__ENV.TOKEN) {
    if (VUS > 1) {
      throw new Error("Single TOKEN cannot be shared safely across VUS > 1 (carts race). Omit TOKEN to auto-signup per VU, or pass TOKENS.");
    }
    return { tokens: [__ENV.TOKEN] };
  }

  const runId = `${Date.now()}-${Math.floor(Math.random() * 1e6)}`;
  const tokens = [];
  for (let i = 1; i <= VUS; i++) {
    const email = `loadtest-${runId}-vu${i}@scalecart.local`;
    const res = http.post(
      `${BASE}/api/auth/signup`,
      JSON.stringify({ email, password: "loadtest-password-123", fullName: `Load Test VU ${i}` }),
      { headers: { "Content-Type": "application/json" } }
    );
    if (res.status !== 201) {
      throw new Error(`Failed to sign up ${email}: HTTP ${res.status} ${res.body}`);
    }
    tokens.push(res.json("token"));
  }
  return { tokens };
}

export default function (data) {
  const token = data.tokens[(__VU - 1) % data.tokens.length];
  const headers = { Authorization: `Bearer ${token}`, "Content-Type": "application/json" };

  const add = http.post(
    `${BASE}/api/cart/items`,
    JSON.stringify({ productId: PRODUCT_ID, quantity: 1 }),
    { headers }
  );
  check(add, { "add to cart 200": (r) => r.status === 200 });

  const checkout = http.post(
    `${BASE}/api/orders/checkout`,
    JSON.stringify({ paymentToken: "tok_success" }),
    { headers }
  );
  check(checkout, { "checkout 201": (r) => r.status === 201 });

  sleep(0.2);
}
