import http from "k6/http";
import { check } from "k6";

const TARGET = __ENV.TARGET || "http://host.docker.internal:8080/api/bench/unguarded";

export const options = {
  vus: Number(__ENV.VUS || 50),
  duration: __ENV.DURATION || "30s",
};

export default function () {
  const response = http.get(TARGET);
  check(response, { "status is 200": (r) => r.status === 200 });
}
