# Security Audit — ExploreNEXT (Phase 12)

Source-level review of all five services (Spring Security 6). Each finding cites the file it was
found in. **Status** reflects what Phase 12 remediated in-repo vs. what remains.

## Critical

### C1 — Default `INTERNAL_SERVICE_KEY` + `permitAll` on `/api/v1/internal/**`
The internal service key defaulted to the committed value `explorenext-internal-dev`
(`auth AppProperties.java:27`, and `${INTERNAL_SERVICE_KEY:explorenext-internal-dev}` in auth/booking/social yml).
`/api/v1/internal/**` is `permitAll` (`auth SecurityConfig.java`) and performs privileged account
mutations (deactivate/activate/partner-status/profile) authenticated only by that header.
**Impact**: with the default key, anyone reaching the service can deactivate users, flip partner status, rewrite profiles.
**Status: PARTIALLY FIXED.** Added `SecuritySecretsValidator` (auth) that **fails startup in prod**
if the internal key is unset/default or JWT secret is weak. **Still required for launch**: put
internal routes on a cluster-internal network/port (NetworkPolicy) and use constant-time comparison.

## High

### H1 — Wildcard CORS with credentials on all five services
`allowedOriginPatterns("*")` + `allowCredentials(true)` in every `SecurityConfig`.
**Status: FIXED.** All five now read `app.cors.allowed-origins` (env `APP_CORS_ALLOWED_ORIGINS`):
an explicit allow-list uses `allowCredentials(true)`; the dev fallback uses `*` with
`allowCredentials(false)` (safe with Bearer-token auth). Prod configs/compose/k8s set explicit origins.

### H2 — No rate limiting anywhere
`RateLimitConfig` is an empty stub; no throttling on login/register/refresh/forgot-password/verify-email.
**Status: NOT FIXED (launch blocker).** Recommend bucket4j (Redis-backed) on auth endpoints + a global per-IP limit at the ingress. Account lockout exists for login only.

### H3 — Forgeable mock payment webhook
`/api/v1/finance/webhooks/**` is `permitAll`; `MockPaymentProvider` accepts the literal signature `"mock-sig"`; `WebhookService` passes an empty secret. Real providers' stub `verifyWebhookSignature` returns `false` (real webhooks always rejected).
**Status: NOT FIXED (launch blocker).** See `docs/payments-and-jobs.md`. Profile-guard the mock route; implement real HMAC verification.

### H4 — Shared symmetric JWT secret across all services
Every service holds the same HMAC secret. Leak in one = token forgery for all.
**Status: DOCUMENTED.** Recommend RS256/ES256 (auth holds private key; peers verify with public key).

## Medium

| # | Finding | Status |
|---|---------|--------|
| M1 | Refresh tokens not rotated / no reuse detection (`auth AuthService.refreshToken`) | NOT FIXED — rotate + reuse-detection recommended |
| M2 | Logout doesn't revoke access token; `TokenBlacklistService` unused; no `jti` | NOT FIXED — short TTL mitigates (15m) |
| M3 | OTP verification not attempt-limited (brute-forceable) | NOT FIXED — needs lockout + rate limit |
| M4 | Social upload lacks content-type allow-list (place-service has one) | NOT FIXED — mirror place-service MIME allow-list |
| M5 | Security headers only on auth-service | **FIXED** — CSP + `X-Frame-Options: DENY` (+ default nosniff) added to place/trip/booking/social |
| M6 | Multipart limits unset on 4 services (memory-DoS) | NOT FIXED — set `spring.servlet.multipart.*` per service |

## Low

| # | Finding | Status |
|---|---------|--------|
| L1 | Client-controlled `authorName` on social posts (spoofing) | NOT FIXED — derive from profile |
| L2 | User enumeration on resend-verification (404 for unknown) | NOT FIXED — return generic 200 |
| L3 | Non-constant-time key comparison (`.equals`) | NOT FIXED — use `MessageDigest.isEqual` |
| L4 | `X-Forwarded-For` trusted unconditionally for audit IP | NOT FIXED — trust only known proxies |
| L5 | Weak dev DB password / on-disk secret (gitignored, not committed) | INFORMATIONAL |
| L6 | Some admin bodies lack `@Valid` | NOT FIXED — low impact (ADMIN-gated) |

## Verified-good (no action)

JWT signatures always verified (HS256, no `alg:none`); `${JWT_SECRET}` has no unsafe default;
BCrypt passwords never returned in DTOs; ownership/IDOR enforced in the service layer
(`BookingService.requireUserBooking`, `TripService.loadOwned`, `PostService.delete`); SQL/JPQL
fully parameterized; Mongo uses derived queries (no string-built queries); no SSRF (fixed external
hosts, official Google token verifier); all request bodies are DTOs (no mass assignment); finance
audit logging present.

## Phase 12 security deltas (this pass)

- ✅ Env-driven CORS allow-list on all 5 services (H1).
- ✅ Security headers (CSP, frame-deny) on the 4 services that lacked them (M5).
- ✅ Prod fail-fast for default internal key / weak JWT secret (C1, partial).
- ✅ Actuator scrape endpoints permitted but kept off the public ingress.
