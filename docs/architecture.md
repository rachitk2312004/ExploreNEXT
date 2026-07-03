# ExploreNEXT — Architecture

## Overview

ExploreNEXT is a smart-travel platform composed of **five independent Spring Boot 3 / Java 21
microservices**, a **Next.js 15 web app**, and an **Expo React Native mobile app**. Services are
stateless (JWT-based auth) and share a symmetric signing secret so any service can validate a token
issued by `auth-service`.

| Service | Port | Datastores | Responsibility |
|---------|------|-----------|----------------|
| auth-service | 8080 | Postgres, Redis | Registration, login, JWT, OAuth2 (Google), RBAC, profiles, partners, subscriptions |
| place-service | 8081 | Postgres, Redis, Cloudinary | Places, search, categories, reviews, moderation |
| trip-service | 8082 | Postgres, Redis, WebClient (OpenWeather/Maps) | AI trip planner, itinerary, budget, weather |
| booking-service | 8083 | Postgres, Redis, WebSocket | Marketplace, bookings, partners, finance/payments, settlements |
| social-service | 8084 | Postgres, MongoDB, Redis, WebSocket | Social feed, posts, verified reviews, admin analytics/moderation |

## Service topology

```mermaid
graph TD
  subgraph Clients
    W[Web · Next.js 15]
    M[Mobile · Expo RN]
  end
  IGW[Ingress / API Gateway]
  W --> IGW
  M --> IGW
  IGW --> AUTH[auth-service :8080]
  IGW --> PLACE[place-service :8081]
  IGW --> TRIP[trip-service :8082]
  IGW --> BOOK[booking-service :8083]
  IGW --> SOC[social-service :8084]

  AUTH --- PG[(PostgreSQL)]
  PLACE --- PG
  TRIP --- PG
  BOOK --- PG
  SOC --- PG
  SOC --- MONGO[(MongoDB)]
  AUTH --- REDIS[(Redis)]
  PLACE --- REDIS
  TRIP --- REDIS
  BOOK --- REDIS
  SOC --- REDIS

  BOOK -. internal X-Service-Key .-> AUTH
  SOC  -. eligibility check .-> BOOK
  TRIP -. weather/maps .-> EXT[(External APIs)]
  PLACE -. media .-> CLD[(Cloudinary)]

  subgraph Observability
    PROM[Prometheus] --> AUTH & PLACE & TRIP & BOOK & SOC
    GRAF[Grafana] --> PROM
  end
```

## Cross-service communication

- **Client → service**: Bearer JWT (`Authorization: Bearer …`), validated per-service by `JwtAuthenticationFilter`.
- **Service → service (internal)**: `X-Service-Key` header (`INTERNAL_SERVICE_KEY`). Used by booking→auth (partner linkage) and social→booking (verified-review eligibility). These routes are not JWT-protected — the key is the trust boundary (hardened in Phase 12: startup fails if the default key is used in prod).
- **Correlation**: every request gets an `X-Correlation-Id` (generated or propagated) via `CorrelationIdFilter`, surfaced in logs (`%X{correlationId}`) and echoed on responses. Clients/services should forward it downstream for end-to-end tracing.

## Authentication flow

```mermaid
sequenceDiagram
  participant C as Client
  participant A as auth-service
  C->>A: POST /auth/login (email, password)
  A->>A: verify BCrypt, issue access(15m)+refresh(7d/30d)
  A-->>C: { accessToken, refreshToken }
  C->>A: POST /auth/refresh (refreshToken)
  A-->>C: new token pair
  Note over C,A: Access token validated locally by every service via shared HMAC secret
```

## Request lifecycle (per service)

```
CorrelationIdFilter (MDC + X-Correlation-Id)
  → CORS
  → JwtAuthenticationFilter (parse+validate JWT, set SecurityContext)
  → Spring Security authorization (permitAll / hasRole / authenticated)
  → Controller → Service (@Transactional) → Repository (JPA/Mongo)
  → Response (+ security headers: CSP, X-Frame-Options, nosniff)
```

## Key design decisions

- **Stateless services** — horizontal scaling via HPA; no sticky sessions (except auth OAuth2 login which uses `IF_REQUIRED` server sessions during the browser redirect).
- **`open-in-view: false`** everywhere — no lazy loading in the view layer; mapping happens inside the transaction.
- **Redis** — caching (`@Cacheable`), distributed booking hold locks (`SET NX` + TTL), trending feed cache.
- **Flyway** — versioned, forward-only DB migrations (validate-on-migrate in prod).
- **Money** — `BigDecimal` (scale 2, `HALF_UP`) throughout finance.

## Known architectural constraints (see Production Readiness Report)

- WebSocket uses an in-memory simple broker → does not fan out across replicas without an external relay (STOMP/Redis).
- Payment providers are stubs (see `docs/payments-and-jobs.md`).
- Symmetric JWT secret shared by all services (consider asymmetric RS256 for blast-radius reduction).
