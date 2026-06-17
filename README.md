# rate-guardian

A distributed **rate limiter** and **circuit breaker** for Spring Boot, backed
by Redis, with a live dashboard. Drop the starter into any application, annotate
the methods you want to protect, and watch the state in real time.

Resilience infrastructure is invisible until it fails. `rate-guardian` makes the
two most common safeguards — throttling abusive traffic and shedding load from a
failing dependency — atomic, distributed across instances, and observable.

```
                        ┌──────────────────────────┐
   HTTP request  ─────▶ │  @RateLimited  (AOP)      │ ──▶ 429 + Retry-After
                        │  @CircuitProtected (AOP)  │ ──▶ 503 / fallback
                        └────────────┬─────────────┘
                                     │ atomic Lua (EVALSHA)
                                     ▼
                        ┌──────────────────────────┐
                        │          Redis           │  sliding-window counters
                        │  (shared by N instances) │  circuit state machine
                        └────────────┬─────────────┘
                                     │ SSE  /rate-guardian/api/stream
                                     ▼
                        ┌──────────────────────────┐
                        │   Next.js dashboard       │  live circuit + traffic
                        └──────────────────────────┘
```

## Highlights

- **Sliding-window counter** rate limiting, computed in a single atomic Redis
  Lua script — no race between read and increment, one round trip per check.
- **Distributed circuit breaker** with `CLOSED` / `OPEN` / `HALF_OPEN` states and
  the rolling window stored *in Redis*, so every instance shares one view of a
  failing dependency instead of each tripping independently.
- **Pluggable by annotation** — `@RateLimited` and `@CircuitProtected` on any
  Spring bean method, with SpEL keys (`#userId`, `#request.remoteAddr`).
- **Spring Boot auto-configuration** — add the dependency, get the limiter, the
  breaker registry, the exception-to-HTTP mapping, and the dashboard backend.
- **Live dashboard** over Server-Sent Events.
- **Documented benchmarks** (below).

## Stack

Java 25 · Spring Boot 4.0.6 · Spring Data Redis (Lettuce) · Redis 7 ·
Next.js 15 + TypeScript + Tailwind · Testcontainers · k6.

## Project layout

```
rate-guardian/
├── rate-guardian-core/     the reusable starter (limiter, breaker, dashboard backend)
├── rate-guardian-demo/     example app wired with the starter
├── dashboard/              Next.js live UI
├── benchmarks/             k6 load scripts + results
└── docker-compose.yml      Redis for local dev
```

## Quick start

Requires JDK 25, Docker, and Node 20+.

```bash
# 1. Redis
docker compose up -d redis

# 2. Demo API (http://localhost:8080)
./mvnw -pl rate-guardian-demo spring-boot:run

# 3. Dashboard (http://localhost:3000)
cd dashboard && npm install && npm run dev
```

Then exercise it:

```bash
# Rate limit: 5 requests / 10s per client IP -> 6th is 429
for i in $(seq 1 6); do curl -s -o /dev/null -w "%{http_code}\n" localhost:8080/api/limited; done

# Trip the circuit: make the downstream fail, then call it repeatedly
curl -X POST "localhost:8080/api/downstream/failing?value=true"
for i in $(seq 1 8); do curl -s -o /dev/null localhost:8080/api/downstream; done
curl -s localhost:8080/rate-guardian/api/circuits   # -> downstream is OPEN
```

## Usage

Add the starter to any Spring Boot app:

```xml
<dependency>
    <groupId>com.rateguardian</groupId>
    <artifactId>rate-guardian-core</artifactId>
    <version>0.1.0</version>
</dependency>
```

Annotate the methods you want protected:

```java
@GetMapping("/api/search")
@RateLimited(key = "#request.remoteAddr", limit = 100, windowMillis = 60_000)
public List<Result> search(String q) { ... }

@CircuitProtected(name = "payments", fallback = "queueForLater")
public Receipt charge(Order order) { ... }

public Receipt queueForLater(Order order) { ... }   // same signature
```

- `@RateLimited` throws `RateLimitExceededException` → **429** with a
  `Retry-After` header.
- `@CircuitProtected` throws `CircuitOpenException` → **503**, or invokes
  `fallback` if one is named.

Both exceptions are mapped to HTTP by an auto-configured `@RestControllerAdvice`.

## How it works

### Sliding-window counter

Each check runs [`sliding_window.lua`](rate-guardian-core/src/main/resources/scripts/sliding_window.lua).
It keeps a counter for the current and previous fixed window and estimates the
rate as a weighted blend:

```
estimate = previousCount * (fraction of previous window still in view) + currentCount
```

This is O(1) in memory (two integer keys per limiter key) and computed
atomically inside Redis, so concurrent requests can never both read-then-exceed
the limit. A precise sorted-set log is a natural alternative; the weighted
counter is used here for its constant memory footprint.

### Circuit breaker

State lives in a Redis hash plus a capped outcome list, mutated by two atomic
scripts ([`cb_allow.lua`](rate-guardian-core/src/main/resources/scripts/cb_allow.lua),
[`cb_record.lua`](rate-guardian-core/src/main/resources/scripts/cb_record.lua)):

- **CLOSED** — calls pass; each outcome is recorded. When the failure rate over
  the rolling window reaches the threshold (after a minimum number of calls), the
  circuit trips to **OPEN**.
- **OPEN** — calls are rejected immediately. After `waitDurationInOpenState` the
  next call is promoted to **HALF_OPEN**.
- **HALF_OPEN** — a limited number of probe calls are admitted. Enough successes
  close the circuit; any failure re-opens it.

Because the state is in Redis, all instances behind a load balancer agree on
whether a dependency is healthy.

## Dashboard

`http://localhost:3000` renders one card per circuit (state, failure rate, call
counts) and a rate-limit panel (allowed vs blocked, top blocked keys). It
subscribes to `GET /rate-guardian/api/stream` (SSE); the backend pushes a
snapshot on every state change and once per second otherwise.

## Configuration

All under the `rate-guardian` prefix:

| Property | Default | Description |
|---|---|---|
| `key-prefix` | `rate-guardian` | Prefix for all Redis keys |
| `dashboard.enabled` | `true` | Expose dashboard REST + SSE |
| `dashboard.base-path` | `/rate-guardian/api` | Base path for dashboard endpoints |
| `dashboard.snapshot-interval-ms` | `1000` | SSE heartbeat interval |
| `dashboard.allowed-origins` | `http://localhost:3000` | CORS origins for the dashboard |
| `circuit-breaker.failure-rate-threshold` | `50` | % failures that trips the circuit |
| `circuit-breaker.sliding-window-size` | `20` | Outcomes kept in the rolling window |
| `circuit-breaker.minimum-number-of-calls` | `10` | Calls before the rate is evaluated |
| `circuit-breaker.wait-duration-in-open-state` | `10s` | OPEN → HALF_OPEN delay |
| `circuit-breaker.permitted-calls-in-half-open` | `3` | Probe calls / successes to close |

## Benchmarks

Same handler with and without a per-request `@RateLimited` check, Apple M4,
Redis in Docker, 50 VUs for 15s (full method in [benchmarks/RESULTS.md](benchmarks/RESULTS.md)):

| Scenario | Throughput | Median | p95 |
|---|---:|---:|---:|
| Baseline (no guardian) | **74,226 req/s** | 0.57 ms | 1.42 ms |
| Guarded (rate-guardian) | **19,011 req/s** | 2.45 ms | 4.00 ms |

The guardian sustains ~19k req/s through a Redis-backed distributed limiter,
adding ~1.9 ms median latency; the cost is the Redis round trips, so throughput
scales with Redis rather than the app instance.

```bash
DURATION=15s VUS=50 ./benchmarks/run.sh   # uses host k6, or k6-in-Docker as fallback
```

## Testing

Integration tests run against a real Redis via Testcontainers:

```bash
./mvnw test
```

- Limiter: allows up to the limit, blocks past it, isolates keys.
- Breaker: trips on the failure rate, recovers through HALF_OPEN, re-opens on a
  failed probe.
- Demo: end-to-end 429 with `Retry-After`, and a circuit that opens under a
  failing downstream.

> On very recent Docker daemons Testcontainers' bundled client may report
> `client version is too old`. The build pins the API version via the
> `docker.api.version` property (default `1.43`); override with
> `-Ddocker.api.version=<your daemon version>` if needed.

## Future work

Multi-tenant quota config UI · dashboard authentication · Prometheus/Grafana
dashboards · precise sorted-set log limiter mode · Redis Cluster sharding.
