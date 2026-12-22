// k6 load test: public product list/search through the gateway (read path).
// Usage: k6 run -e BASE_URL=http://localhost:8080 -e VUS=20 -e DURATION=30s load-test/products.js
import http from "k6/http";
import { check, sleep } from "k6";
export const options = {
  vus: Number(__ENV.VUS || 20),
  duration: __ENV.DURATION || "30s",
  thresholds: { http_req_failed: ["rate<0.01"], http_req_duration: ["p(95)<1000"] },
};
const BASE = __ENV.BASE_URL || "http://localhost:8080";
export default function () {
  const page = Math.floor(Math.random() * 3);
  const res = http.get(`${BASE}/api/products?page=${page}&size=20`);
  check(res, { "status 200": (r) => r.status === 200 });
  const search = http.get(`${BASE}/api/products/search?q=widget&page=0&size=20`);
  check(search, { "search 200": (r) => r.status === 200 });
  sleep(0.1);
}
