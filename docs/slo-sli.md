# SLOs / SLIs — ExploreNEXT

## Service Level Indicators (measured from Micrometer/Prometheus)

| SLI | Definition (PromQL) |
|-----|---------------------|
| Availability | `1 - (sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) / sum(rate(http_server_requests_seconds_count[5m])))` |
| Latency (p95) | `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` |
| Error rate | 5xx ratio per service |
| Freshness (feed) | age of `trendingFeed` cache entries |

## Service Level Objectives (initial targets, 30-day window)

| Domain | SLO |
|--------|-----|
| **Availability** (all core read/write APIs) | 99.9% (≈ 43m downtime/month) |
| **Latency** — read APIs (search, feed, detail) | p95 < 400ms, p99 < 1s |
| **Latency** — write APIs (booking reserve/confirm, payment initiate) | p95 < 800ms, p99 < 2s |
| **Auth** login/refresh | p95 < 500ms, availability 99.95% |
| **Payment webhook processing** | 99.99% eventually processed (with retry/DLQ once implemented) |

## Error budgets

- 99.9% availability → **0.1% monthly error budget**. The `HighServerErrorRate` alert (5% 5xx for
  5m) fires on fast burn; a slow-burn alert (budget consumption) should be added once baseline
  traffic is known.

## Alert → SLO mapping

| Alert (in `alert.rules.yml`) | Protects SLO |
|------------------------------|--------------|
| `ServiceDown` | Availability |
| `HighServerErrorRate` | Availability / error budget |
| `HighRequestLatencyP95` | Latency |
| `JvmHeapPressure`, `HikariPoolExhaustion` | Availability (leading indicators) |
| `PaymentWebhookFailures` | Payment processing SLO |

## Capacity signals

- HPA scales on CPU 70%. Add custom metrics (request rate / queue depth) once traffic patterns
  are known. Watch `hikaricp_connections_pending` — sustained > 0 means the DB pool, not CPU, is
  the bottleneck (raise `DB_POOL_MAX` or the DB tier before adding replicas).
