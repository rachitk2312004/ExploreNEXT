# Developer Onboarding — ExploreNEXT

Welcome. This gets you from zero to a running local platform.

## Prerequisites

- Java 21 (Temurin), Maven 3.9+
- Node 20+, npm
- PostgreSQL 16, Redis 7, MongoDB 7 (Homebrew or Docker)
- (mobile) Expo tooling / Android Studio / Xcode

## Repo layout

```
auth-service/  place-service/  trip-service/  booking-service/  social-service/   # Spring Boot
web/           # Next.js 15
mobile/        # Expo React Native
deploy/        # docker-compose.prod, k8s, helm
monitoring/    # prometheus, grafana
docs/          # this documentation set
.github/workflows/  # CI, CodeQL, dependency scan, docker publish
```

## Fastest path: Docker Compose

```bash
cd deploy
cp .env.prod.example .env.prod   # dev-friendly values are fine locally
# build jars
for s in auth-service place-service trip-service booking-service social-service; do (cd ../$s && mvn -q clean package -DskipTests); done
docker compose -f docker-compose.prod.yml --env-file .env.prod up -d --build
```

## Manual (per service) — see root `README.md`

```bash
cd auth-service
cp .env.example .env         # set DB creds + JWT_SECRET (must match across all services)
set -a && source .env && set +a
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```
Swagger UI per service at `http://localhost:<port>/swagger-ui.html`.

> **JWT_SECRET must be identical** across auth/place/trip/booking/social — tokens are validated
> locally by every service with the shared HMAC key.

## Web / Mobile

```bash
cd web && cp .env.local.example .env.local && npm i && npm run dev     # :3000
cd mobile && cp .env.example .env && npm i && npm start                # Expo :8085
```

## Build gates (run before every PR)

```bash
# backend (per service)
mvn clean verify

# web
cd web && npm run type-check && npm run lint && npm run build

# mobile
cd mobile && npm run type-check
```
CI enforces all of these (`.github/workflows/ci.yml`).

## Conventions

- **DTOs, never entities**, on request bodies (mass-assignment safety).
- Validate inputs with Bean Validation (`@Valid` + annotations).
- Enforce ownership in the **service layer** (e.g. `findByIdAndOwnerUserId…`), not just controllers.
- Money = `BigDecimal` (scale 2, `HALF_UP`).
- New DB changes = new Flyway `V*` file (never edit an applied one); additive/backward-compatible.
- Forward `X-Correlation-Id` on internal calls.
- Public endpoints are explicit in each `SecurityConfig`; default is `authenticated()`.

## Where things live

| Concern | Location |
|---------|----------|
| Security / JWT | `<svc>/…/config/SecurityConfig.java`, `…/security/` |
| Correlation IDs | `<svc>/…/observability/CorrelationIdFilter.java` |
| Config properties | `<svc>/…/config/AppProperties.java`, `application*.yml` |
| Migrations | `<svc>/src/main/resources/db/migration/` |
| Finance/payments | `booking-service/…/finance/**` |
| AI planner | `trip-service/…/ai/**` |

## Further reading

- `docs/architecture.md`, `docs/database.md`, `docs/observability.md`
- `docs/runbooks.md`, `docs/incident-response.md`
- `docs/security-audit.md`, `docs/performance-audit.md`, `docs/payments-and-jobs.md`
- `PRODUCTION_READINESS_REPORT.md`
