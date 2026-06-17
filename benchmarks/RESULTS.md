# Benchmark results

Throughput and latency of an endpoint **without** the guardian versus the same
endpoint **with** a `@RateLimited` sliding-window check on every request.

## Method

- Load generator: [k6](https://k6.io) running on the host against `localhost:8080`.
- Two endpoints in `rate-guardian-demo`:
  - `/api/bench/unguarded` — plain handler, no guardian.
  - `/api/bench/guarded` — same handler behind `@RateLimited` with a limit high
    enough never to throttle, so the number reflects pure overhead (one atomic
    Redis Lua call plus a metrics increment per request).
- 50 virtual users, 15s per scenario.

```bash
docker compose up -d redis
./mvnw -pl rate-guardian-demo spring-boot:run    # in another shell
DURATION=15s VUS=50 ./benchmarks/run.sh
```

## Environment

| | |
|---|---|
| CPU | Apple M4 (10 cores) |
| Memory | 16 GB |
| OS | macOS (darwin arm64) |
| Java | OpenJDK 25.0.3 |
| Spring Boot | 4.0.6 |
| Redis | 7.4 (Docker, loopback) |

## Results

| Scenario | Throughput | Median | p90 | p95 |
|---|---:|---:|---:|---:|
| Baseline (no guardian) | **74,226 req/s** | 0.57 ms | 0.93 ms | 1.42 ms |
| Guarded (rate-guardian) | **19,011 req/s** | 2.45 ms | 3.59 ms | 4.00 ms |

The guardian sustains ~19k req/s through a Redis-backed distributed
sliding-window limiter, adding ~1.9 ms of median latency at this concurrency.
The cost is dominated by the per-request round trips to Redis; throughput scales
with Redis, not with the application instance.

> Numbers depend heavily on Redis locality. Here Redis is a Docker container on
> the same host; a co-located or Unix-socket Redis lowers the overhead, a remote
> Redis raises it.
