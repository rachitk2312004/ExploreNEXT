# Runbooks — ExploreNEXT

Operational playbooks for common production scenarios. Each assumes access to `kubectl`, Grafana,
Prometheus, and the DB.

## Quick reference

| Symptom | Runbook |
|---------|---------|
| A service is down / crash-looping | [Service down](#service-down) |
| High 5xx / error budget burn | [Elevated errors](#elevated-errors) |
| Slow API / high latency | [High latency](#high-latency) |
| DB pool exhausted | [DB pool saturation](#db-pool-saturation) |
| Payments not confirming | [Payment issues](#payment-issues) |
| Booking holds stuck | [Stuck booking holds](#stuck-booking-holds) |
| Restore from backup | [DB restore](#db-restore) |

---

## Service down
1. `kubectl -n explorenext get pods -l app=<svc>` — check restarts / CrashLoopBackOff.
2. `kubectl -n explorenext logs <pod> --previous` — look for startup exceptions (grep the `correlationId`).
3. Common causes: missing secret (JWT/INTERNAL key → `SecuritySecretsValidator` fails fast), DB/Redis unreachable (readiness probe never passes), bad migration.
4. If a migration failed: check `flyway_schema_history`; do **not** hand-edit — see `docs/database.md` rollback.
5. Roll back: `kubectl rollout undo deployment/<svc>` (or `helm rollback explorenext`).

## Elevated errors
1. Grafana → Service Overview → 5xx panel; identify the service.
2. `sum by (uri,status) (rate(http_server_requests_seconds_count{service="<svc>",status=~"5.."}[5m]))` to find the failing endpoint.
3. Tail logs filtered by the endpoint + correlation IDs of failing requests.
4. If a single dependency (Redis/DB/external API) → check its health; consider feature-flagging the dependent path.

## High latency
1. Grafana p95/p99 panel → identify service + endpoint.
2. Check `hikaricp_connections_pending` (DB contention) and `jvm_gc_pause_seconds` (GC).
3. For search (place-service): confirm indexes present (`V3__performance_indexes`) and batch fetching on.
4. Check external calls (trip-service OpenWeather/Maps) for upstream slowness; they should have timeouts.

## DB pool saturation
1. Alert `HikariPoolExhaustion` / `pending > 0`.
2. Short term: raise `DB_POOL_MAX` env (rolling restart) or scale the DB tier.
3. Investigate long-running/leaked connections: `leak-detection-threshold: 30000` logs stack traces of connections held > 30s.
4. Check for N+1 or missing pagination on a hot endpoint.

## Payment issues
1. Confirm active provider: `PAYMENT_PROVIDER` env. **MOCK** is for non-prod only.
2. Real webhooks failing signature → verify the provider webhook secret env is set and matches the dashboard.
3. Check `finance_webhook_events` for `processed=false` + `retry_count`. (Reprocessor/DLQ is a launch blocker — see `docs/payments-and-jobs.md`.)
4. Reconcile: compare provider dashboard payments vs `finance_payments` for the window.

## Stuck booking holds
1. Holds expire via `*BookingScheduler` (fixedDelay 120–300s). Verify the scheduler pool is running (`spring.task.scheduling.pool.size: 4`).
2. Check Redis lock keys `booking:lock:*` TTLs. Lock TTL (15m) < hold window (30m) by design.
3. Manually expire: run the service query that flips `PENDING & holdExpiresAt < now → EXPIRED` (see `*BookingService.expireStaleHolds`).

## DB restore
1. Identify snapshot / PITR timestamp before the incident.
2. Restore into a **new** instance first, verify integrity, then cut over (never restore in place under load).
3. `pg_restore --clean --if-exists` per DB (see `docs/database.md`).
4. After restore, run `flyway:validate` per service to confirm schema/version alignment.
5. Re-point `DB_HOST`, rolling-restart services, verify `/actuator/health/readiness`.

## Rotating secrets
- **JWT_SECRET**: because it's symmetric and shared, rotate across all 5 services together; expect all existing access tokens to become invalid (users re-login; refresh tokens in DB survive only if the new secret is applied atomically — plan a short auth blip or dual-key rotation).
- **INTERNAL_SERVICE_KEY**: rotate on auth + booking + social simultaneously.
- **DB/Redis creds**: update the k8s Secret, rolling-restart.
