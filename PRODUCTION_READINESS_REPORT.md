# ExploreNEXT — Production Readiness Report (Phase 12)

**Scope**: full-monorepo hardening audit + infrastructure/observability implementation, no new
product features, all existing build gates kept green.
**Date**: Phase 12 — Production Hardening & Launch Readiness.
**Verdict**: **CONDITIONAL GO** — infrastructure, observability, and deployment are launch-ready;
**public launch is NO-GO until the payment + rate-limiting blockers below are closed.**

> Detailed evidence lives in `docs/security-audit.md`, `docs/performance-audit.md`,
> `docs/payments-and-jobs.md`, `docs/architecture.md`, `docs/database.md`, `docs/observability.md`,
> `docs/slo-sli.md`, `docs/runbooks.md`, `docs/incident-response.md`, `docs/onboarding.md`.

---

## 1. Executive summary

ExploreNEXT is a well-structured 5-service platform with solid security fundamentals (JWT signature
validation, service-layer ownership checks, parameterized queries, DTO boundaries, correct money
handling). Phase 12 closed a large slice of the operational gap: **every service now exposes
Prometheus metrics, health probes, correlation IDs, and structured log context**; a **full
deployment stack** (Docker Compose, Kubernetes, Helm), **CI/CD**, and **monitoring** were added; and
several concrete security/performance fixes landed with **all build gates green**.

The remaining blockers are concentrated and well-understood: **payments are entirely stub/mock**
(no real gateway, webhook verification always fails) and there is **no rate limiting**. These must
be resolved before taking real money or opening public signup.

## 2. Estimated production readiness

| Dimension | Readiness | Notes |
|-----------|-----------|-------|
| Architecture & code quality | 90% | clean, no stray TODO/FIXME; documented constraints |
| Security | 65% | fundamentals good; rate limiting, payment webhook, internal-network isolation outstanding |
| Performance | 80% | N+1 mitigated via batch fetch + indexes; two hot paths need projection refactor |
| Observability | 90% | metrics/health/correlation done; distributed tracing is a config away |
| Deployment / IaC | 90% | compose + k8s + helm + prod profiles + blue/green-ready |
| CI/CD | 85% | build/test/CodeQL/Trivy/dep-review/docker-publish; add coverage gate |
| Testing | 55% | 54 backend unit/integration tests pass; no load/stress/chaos/e2e |
| Payments | 25% | **stubs only — launch blocker** |
| Monitoring | 85% | dashboards + alerts + SLOs defined |
| **Overall** | **~72%** | **Conditional Go** |

## 3. Launch blockers (must fix before public launch)

1. **Payments are stub/mock (P1, P2)** — no real Razorpay/Stripe; webhook signature verification
   always returns `false`; mock webhook is `permitAll` and forgeable. → `docs/payments-and-jobs.md`.
2. **No rate limiting (H2)** — login/register/refresh/forgot-password/OTP are unthrottled →
   credential stuffing, OTP brute force, reset-email flooding.
3. **Internal API isolation (C1)** — startup now fails on default key in prod (fixed), but
   `/api/v1/internal/**` must additionally be network-isolated (NetworkPolicy / separate port).
4. **Payment webhook retry/DLQ (P7)** — a failed webhook is silently lost; `retry_count` is dead code.
5. **Refund → wallet reconciliation (P5)** — refunds don't claw back partner wallet balances.

## 4. Critical / High / Medium / Low issues

**Critical**: C1 internal key + permitAll (partially fixed — see blockers); P1/P2 payment stubs.
**High**: H2 no rate limiting · H3 forgeable webhook · H4 shared symmetric JWT secret · P3 sync
capture · P4 non-atomic idempotency · P5 refund wallet gap · P7 no DLQ · P8 mock payout · place-search N+1.
**Medium**: M1 refresh rotation · M2 access-token revocation · M3 OTP brute force · M4 social upload
MIME · M6 multipart limits · trip Trip N+1 · unbounded social lists · WebSocket single-broker ·
P9–P12 (refund id, sequence numbers, currency, reconciliation job).
**Low**: L1 author spoofing · L2 user enumeration · L3 constant-time compare · L4 XFF trust ·
Redis lock owner-check · L6 `@Valid` on admin bodies.

Full detail + file references: `docs/security-audit.md`, `docs/performance-audit.md`.

## 5. What Phase 12 changed in-repo (all gates green)

**Security**
- ✅ Env-driven CORS allow-list on all 5 services (replaces wildcard + credentials) — `SecurityConfig`.
- ✅ Security headers (CSP + `X-Frame-Options: DENY`, default nosniff) added to place/trip/booking/social.
- ✅ `SecuritySecretsValidator` — auth fails startup in prod if internal key is default/unset or JWT secret weak.
- ✅ Actuator scrape endpoints permitted but kept off the public ingress.

**Performance**
- ✅ HikariCP fully tuned (connection/validation timeout, max-lifetime, idle-timeout, leak detection) in all prod profiles.
- ✅ Hibernate batch fetching (`default_batch_fetch_size: 50`) in place/trip/booking prod (mitigates N+1).
- ✅ Redis cache TTLs for trip/booking; Mongo `auto-index-creation` for social (feed indexes now built).
- ✅ Missing FK/lookup indexes added (auth `V5`, place `V3`, trip `V3`).
- ✅ Booking scheduler thread pool sized to 4 (was 1 shared thread).

**Correctness**
- ✅ Fixed settlement **platform-fee double-count** (partners were systematically under-paid); test updated.
- ✅ Fixed a **pre-existing** place-service test-gate failure (`cacheManager` now `@ConditionalOnBean(RedisConnectionFactory)`).

**Observability**
- ✅ Actuator + Micrometer Prometheus registry on all 5; `/actuator/prometheus`, health probes.
- ✅ `CorrelationIdFilter` (X-Correlation-Id, MDC) + correlation id in log pattern on all 5.

**Infrastructure / docs**
- ✅ `deploy/` — `docker-compose.prod.yml`, k8s (namespace/config/secret/deploy/svc/HPA/ingress), Helm chart, prod profiles for the 4 services that lacked them.
- ✅ `monitoring/` — Prometheus scrape + alert rules + Grafana dashboard/provisioning.
- ✅ `.github/workflows/` — CI (build/test all + web/mobile), CodeQL, Trivy + dependency-review + npm-audit, docker publish.
- ✅ `docs/` — architecture, ER/database, observability, SLO/SLI, runbooks, incident response, onboarding, + the three audit reports.

## 6. Infrastructure improvements delivered

- Single-command full-stack bring-up (compose) and cluster deploy (kustomize/Helm).
- Non-root containers, read-only rootfs, dropped capabilities, resource requests/limits.
- Rolling updates with `maxUnavailable: 0` + readiness gating = **blue/green-ready**.
- HPA (CPU-based) per service; DB pool env-tunable.
- Secrets externalized (k8s Secret / env), explicit CORS, no committed prod secrets.

## 7. Testing coverage

- **Backend**: 54 unit/integration tests across 5 services, **all passing** (`mvn test`). Includes
  security (JWT), finance formulas, booking locks, budget engine, AI platform, context-loads.
- **Web / Mobile**: `type-check`, `lint`, `build` gates green (no unit test suite yet).
- **Gaps (recommended)**: JaCoCo coverage gate (CI already uploads reports if present); repository
  slice tests (`@DataJpaTest`) with Testcontainers; controller tests (`@WebMvcTest`); **load**
  (k6/Gatling on search/booking/feed), **stress**, **chaos** (pod/dependency kill), and **e2e**
  (booking + payment + refund happy path). None of these exist yet.

## 8. Remaining technical debt

- Payment subsystem is stub-based (12 items, `docs/payments-and-jobs.md`).
- Symmetric shared JWT secret (move to RS256).
- WebSocket single-node broker (needs external relay to scale).
- Two hot read paths (place search, trip list) still fetch entities where projections would be leaner.
- No message queue — payment/settlement/invoice/notification run inline in the request transaction.
- Schedulers lack per-run error handling + distributed locking (ShedLock).
- Refresh-token rotation / access-token revocation not implemented.

## 9. Items that require environment/resources outside this repo (not done here)

These were requested but need live systems, credentials, or store access:
- **Real Razorpay/Stripe integration** — needs merchant accounts, API keys, webhook secrets.
- **Load / stress / chaos testing** — needs a running environment + load-gen infra.
- **Lighthouse / SEO / a11y audit of web** — needs a deployed site + headless run.
- **Mobile store release + Google OAuth verification** — needs Play/App Store & Google Cloud console access, signing keys, store assets.
- **Grafana dashboards populated with real data** — needs live traffic.

Checklists and configs for all of the above are provided; execution requires those resources.

## 10. Prioritized action plan before public launch

**P0 — blockers (1–2 sprints)**
1. Implement real Razorpay + Stripe (SDK, keys, real HMAC webhook verification, minor-unit conversion). (P1,P2,P11)
2. Add rate limiting (bucket4j/Redis) on auth-sensitive endpoints + ingress global limit. (H2)
3. Network-isolate `/api/v1/internal/**` (NetworkPolicy / separate mgmt port); constant-time key compare. (C1,L3)
4. Webhook idempotency (atomic) + retry/backoff + DLQ + alert; make `Idempotency-Key` required. (P4,P7)
5. Refund → wallet reversal + settlement reconciliation job. (P5,P12)

**P1 — high (next sprint)**
6. Refresh-token rotation + reuse detection; access-token revocation (sessionId/jti check). (M1,M2)
7. OTP attempt lockout; social upload MIME allow-list; multipart limits on all services. (M3,M4,M6)
8. place-search projection refactor + LAZY `@OneToOne`; paginate social review/comment lists.
9. Add JaCoCo coverage gate + repository/controller/e2e tests; smoke load test on top endpoints.

**P2 — medium (pre/post-launch)**
10. RS256 JWT; external WebSocket relay; ShedLock on schedulers + per-run error metrics.
11. Distributed tracing (OTel exporter) + error tracking (Sentry) wiring.
12. Sequence-based order/settlement numbers; slow-query logging on managed DB.

## 11. Go / No-Go

- **Infrastructure, observability, deployment, CI/CD, documentation** → **GO**.
- **Public launch handling real payments & open signup** → **NO-GO** until P0 items (payments,
  rate limiting, internal isolation, webhook DLQ, refund reconciliation) are complete and load-tested.

Once P0 is closed and a load/e2e pass is run against a staging environment, readiness should reach
~90%+ and the platform is Go for public launch.
