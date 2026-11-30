import http from "k6/http";
import { check } from "k6";
import { Counter } from "k6/metrics";

const BASE_URL = __ENV.BASE_URL || "http://orders-api:8080";
const SCENARIO = __ENV.SCENARIO || "baseline";
const RATE = Number(__ENV.RATE || 5);
const DURATION = __ENV.DURATION || "60s";
const PRE_ALLOCATED_VUS = Number(__ENV.PRE_ALLOCATED_VUS || 5);
const MAX_VUS = Number(__ENV.MAX_VUS || 20);

const transportErrors = new Counter("transport_errors");

const isDegraded = SCENARIO === "degradacao";

export const options = {
  scenarios:
    SCENARIO === "ramp"
      ? {
          ramp_load: {
            executor: "ramping-arrival-rate",
            startRate: 2,
            timeUnit: "1s",
            preAllocatedVUs: PRE_ALLOCATED_VUS,
            maxVUs: MAX_VUS,
            stages: [
              { target: RATE, duration: "20s" },
              { target: RATE * 2, duration: "20s" },
              { target: 2, duration: "20s" },
            ],
          },
        }
      : {
          constant_rate: {
            executor: "constant-arrival-rate",
            rate: RATE,
            timeUnit: "1s",
            duration: DURATION,
            preAllocatedVUs: PRE_ALLOCATED_VUS,
            maxVUs: MAX_VUS,
          },
        },
  thresholds: isDegraded
    ? {
        transport_errors: ["count==0"],
      }
    : {
        http_req_failed: ["rate<0.01"],
        http_req_duration: ["p(95)<500"],
        transport_errors: ["count==0"],
      },
};

function pickPath() {
  const r = Math.random();
  if (SCENARIO === "warmup" || SCENARIO === "baseline" || SCENARIO === "recuperacao" || SCENARIO === "ramp") {
    return r < 0.85 ? "/pedidos/1001" : "/pedidos/1001/disponibilidade?cenario=normal";
  }
  if (SCENARIO === "degradacao") {
    if (r < 0.4) return "/pedidos/1001/disponibilidade?cenario=normal";
    if (r < 0.7) return "/pedidos/1001/disponibilidade?cenario=lento";
    return "/pedidos/1001/disponibilidade?cenario=erro";
  }
  return "/pedidos/1001";
}

// 1 requisicao HTTP por iteracao para manter correspondencia direta entre iteracoes/s e req/s
export default function () {
  const path = pickPath();
  const res = http.get(`${BASE_URL}${path}`, { timeout: "6s" });

  if (res.status === 0) {
    transportErrors.add(1);
  }

  check(res, {
    "status valido (nao transporte)": (r) => r.status > 0,
    "status esperado 200": (r) => r.status === 200,
  });
}
