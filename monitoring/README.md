# Monitoring — ExploreNEXT

This directory contains the observability stack that pairs with the metrics exposed by
each backend service at `/actuator/prometheus` (Micrometer + Prometheus registry).

```
monitoring/
├── prometheus/
│   ├── prometheus.yml        # scrape config (one job per service)
│   └── alert.rules.yml       # availability / latency / resource / business alerts
└── grafana/
    ├── provisioning/         # auto-wires the Prometheus datasource + dashboard folder
    └── dashboards/
        └── service-overview.json
```

## Run locally

```bash
cd deploy
docker compose -f docker-compose.prod.yml --env-file .env.prod up -d prometheus grafana
```

- Prometheus: http://localhost:9090 (Status → Targets should show all 5 services UP)
- Grafana:    http://localhost:3001 (admin / `GRAFANA_ADMIN_PASSWORD`)

## Metrics exposed

Every service exposes the Spring Boot / Micrometer defaults:

| Metric | Meaning |
|--------|---------|
| `http_server_requests_seconds_*` | request rate, latency histogram, status codes |
| `jvm_memory_*`, `jvm_gc_*` | heap/non-heap, GC pauses |
| `hikaricp_connections_*` | DB pool active/idle/pending/timeouts |
| `system_cpu_usage`, `process_cpu_usage` | CPU |
| `cache_gets_total`, `cache_puts_total` | Redis cache hit/miss (where `@Cacheable`) |

## SLOs / SLIs

See [`docs/slo-sli.md`](../docs/slo-sli.md). Alert thresholds in `alert.rules.yml` are the
enforcement of those SLOs (availability, p95 latency, error budget burn).
