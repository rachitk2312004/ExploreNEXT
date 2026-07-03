# Performance Audit — ExploreNEXT (Phase 12)

All services are Spring Boot 3.3.5 / Java 21. `open-in-view: false` everywhere (good). Findings cite
real files; **Status** notes Phase 12 remediation.

## Cross-cutting

| Area | Before | Status after Phase 12 |
|------|--------|-----------------------|
| Actuator | only auth-service | **FIXED** — all 5 |
| Micrometer/Prometheus | none | **FIXED** — all 5 (`/actuator/prometheus`) |
| Correlation/trace IDs | none | **FIXED** — `CorrelationIdFilter` + log MDC on all 5 |
| Structured log context | none | **FIXED** — service + correlationId in log pattern |
| HikariCP tuning | only auth-prod (partial) | **FIXED** — full pool tuning in all prod profiles (timeouts, max-lifetime, leak detection) |
| Hibernate batch fetching | none | **FIXED (prod)** — `default_batch_fetch_size: 50`, `jdbc.batch_size: 25` (place/trip/booking prod) |
| Redis cache TTL (trip/booking) | none (would never expire) | **FIXED** — `spring.cache.redis.time-to-live: 600000` |
| Mongo index creation (social) | `auto-index-creation` off → indexes never built | **FIXED** — enabled; feed `{status,createdAt}` + unique like/save now created |
| Missing FK indexes | several | **FIXED** — `V*__performance_indexes` (auth V5, place V3, trip V3) |
| Scheduler thread pool (booking) | 4 jobs on 1 thread | **FIXED** — `spring.task.scheduling.pool.size: 4` |
| Slow-query logging | none | DOCUMENTED — enable `log_min_duration_statement` on managed DB |

## Remaining (not code-fixed; require refactor)

### place-service search N+1 — High
`PlaceSearchService.search()` runs a native `searchPlaces` returning `Place` entities; `PlaceMapper.toCard`
then touches `media`/`ticket`/`categories` per row, and `Place` has three EAGER `@OneToOne`
(`timing`, `ticket`, `restriction`). Up to ~250 queries per search page, uncached.
**Mitigated** by `default_batch_fetch_size: 50` (prod) which collapses the per-row selects into
batched `IN` queries. **Full fix** (recommended): projection/DTO query for cards + make the unused
`@OneToOne` LAZY.

### trip-service Trip hydration — Medium
`Trip` has EAGER `@OneToOne` (`destination`, `transport`, `budgetEstimation`); list loads fire extra
selects per trip. Mitigated by batch fetching; full fix = LAZY + summary projection.

### Unbounded list endpoints — Medium
social `ReviewController.byPlace/bySlug` and `CommentController.list` return unbounded `List<>`.
Recommend `Pageable`. (Indexed, but payload unbounded.)

### WebSocket scale — Medium
booking/social use an in-memory simple broker (`enableSimpleBroker`) → no cross-replica fan-out.
Use an external STOMP relay or Redis pub/sub before scaling those services horizontally with active sockets.

### Redis lock unlock correctness — Low
`RedisDistributedLockClient.unlock` does a blind `delete` without owner check → could delete another
owner's lock after TTL churn. Use compare-and-delete (Lua) with an owner token.

## Positives

- booking-service DB indexing is strong across V1–V14 (partner/inventory/booking/vertical/finance).
- place-service detail path uses `LEFT JOIN FETCH`; `trending` is cached (1h TTL).
- auth login path uses `JOIN FETCH` for roles (no N+1 on the hot path).
- Money handling is correct (`BigDecimal`, scale 2, `HALF_UP`).
