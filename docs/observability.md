# Observability — ExploreNEXT

Phase 12 added a uniform observability baseline to **all five** services.

## What's instrumented

| Capability | How | Endpoint / Field |
|------------|-----|------------------|
| Health (+ k8s probes) | Spring Boot Actuator, `health.probes.enabled` | `/actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness` |
| Metrics | Micrometer + Prometheus registry | `/actuator/prometheus`, `/actuator/metrics` |
| Info | Actuator | `/actuator/info` |
| Correlation IDs | `CorrelationIdFilter` (per service) | request/response header `X-Correlation-Id`, MDC key `correlationId` |
| Structured log context | `logging.pattern.level: "%5p [app,correlationId]"` | every log line carries service + correlation id |

The scrape/permit endpoints (`/actuator/health/**`, `/actuator/info`, `/actuator/prometheus`) are
`permitAll` at the security layer but are **not** exposed through the public ingress (ingress only
routes `/api/**` + `/oauth2`), so metrics stay cluster-internal.

## Key metrics (Micrometer defaults)

- `http_server_requests_seconds_{count,sum,bucket}` — rate, latency histogram, status (RED metrics).
- `jvm_memory_used_bytes` / `jvm_gc_pause_seconds` — heap + GC.
- `hikaricp_connections_{active,idle,pending,timeout_total}` — DB pool health.
- `cache_gets_total{result=hit|miss}` — Redis cache effectiveness (place-service).
- `process_cpu_usage`, `system_load_average_1m`.

## Correlation ID usage

```
Client → (X-Correlation-Id: abc) → service A logs [svc-a,abc]
        → service A calls service B forwarding the header → logs [svc-b,abc]
```

The filter honors an inbound `X-Correlation-Id` or `X-Request-Id`, else generates a UUID. Always
forward it on internal `WebClient`/HTTP calls to keep traces stitched.

## Distributed tracing (next step, not yet wired)

The baseline is trace-ready. To enable full distributed tracing, add
`io.micrometer:micrometer-tracing-bridge-otel` + `io.opentelemetry:opentelemetry-exporter-otlp`
and point `management.otlp.tracing.endpoint` at a collector (Tempo/Jaeger). The correlation-ID
filter already gives log-level correlation in the interim.

## Error tracking hooks

Each service has a `GlobalExceptionHandler`. To ship errors to Sentry/GlassBox, add the Sentry
Spring Boot starter and a DSN env var — the handler is the single integration point. (Left as a
config toggle; no vendor lock-in added.)

## Slow query logging

Enable per-environment via datasource-proxy or Postgres `log_min_duration_statement=500ms` on the
managed instance. Hibernate batch fetching (`default_batch_fetch_size: 50`) was enabled in prod
profiles to reduce N+1 amplification (see performance audit).

## Dashboards & alerts

- Grafana dashboard: `monitoring/grafana/dashboards/service-overview.json` (auto-provisioned).
- Alert rules: `monitoring/prometheus/alert.rules.yml` (availability, 5xx burn, p95 latency, heap, Hikari saturation, webhook failures).
