# Explore Next — Smart Travel Platform

## Project structure

| Directory | Stack | Purpose |
|-----------|-------|---------|
| `auth-service/` | Java 21, Spring Boot 3, PostgreSQL, Redis | REST APIs, JWT, OAuth2, RBAC (port **8080**) |
| `place-service/` | Java 21, Spring Boot 3, PostgreSQL, Redis, Cloudinary | Places, search, reviews, moderation (port **8081**) |
| `trip-service/` | Java 21, Spring Boot 3, PostgreSQL, Redis, OpenWeather, Maps | Smart trip planner & AI engine (port **8082**) |
| `booking-service/` | Java 21, Spring Boot 3, PostgreSQL, Redis, WebSocket | Booking marketplace & partners (port **8083**) |
| `social-service/` | Java 21, Spring Boot 3, PostgreSQL, MongoDB, Redis, WebSocket | Social feed, analytics & moderation (port **8084**) |
| `web/` | Next.js 15, TypeScript, Tailwind, Zustand | Web app + landing + dashboards + place discovery |
| `mobile/` | Expo, TypeScript, Expo Router | iOS/Android app |

## Quick start

### Local prerequisites (Homebrew)

Spring Boot does **not** load `.env` automatically. Before every `mvn spring-boot:run`:

```bash
set -a && source .env && set +a
```

Use the same Postgres user on all services (example):

- `DB_USERNAME=explorenext_user`
- `DB_PASSWORD=123`
- `JWT_SECRET` — **must match** across auth, place, trip, booking, and social

Create databases once (as your macOS Postgres superuser):

```bash
psql -h localhost -d postgres -c "CREATE DATABASE explorenext_auth OWNER explorenext_user;"
psql -h localhost -d postgres -c "CREATE DATABASE explorenext_places OWNER explorenext_user;"
psql -h localhost -d postgres -c "CREATE DATABASE explorenext_trips OWNER explorenext_user;"
psql -h localhost -d postgres -c "CREATE DATABASE explorenext_bookings OWNER explorenext_user;"
psql -h localhost -d postgres -c "CREATE DATABASE explorenext_social OWNER explorenext_user;"
```

Start **Redis** (all services) and **MongoDB** (social only):

```bash
brew services start redis
brew services start mongodb-community   # or: mongodb-community@7.0
```

Stop a service by port: `kill $(lsof -t -i:8081)` (replace `8081` with the service port).

### Auth service
```bash
cd auth-service
cp .env.example .env    # set DB_USERNAME, DB_PASSWORD, JWT_SECRET
set -a && source .env && set +a
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```
Swagger: http://localhost:8080/swagger-ui.html

### Place service
```bash
cd place-service
cp .env.example .env    # same DB user/password and JWT_SECRET as auth
set -a && source .env && set +a
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```
Swagger: http://localhost:8081/swagger-ui.html

### Trip service
```bash
cd trip-service
cp .env.example .env
set -a && source .env && set +a
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```
Swagger: http://localhost:8082/swagger-ui.html

### Booking service
```bash
cd booking-service
cp .env.example .env
set -a && source .env && set +a
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```
Swagger: http://localhost:8083/swagger-ui.html · WebSocket: `ws://localhost:8083/ws`

### Social service
```bash
cd social-service
cp .env.example .env    # set DB_USERNAME, DB_PASSWORD, JWT_SECRET (match auth)
set -a && source .env && set +a
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

`MONGODB_URI` is already in `.env` (`mongodb://localhost:27017/explorenext_social`). Mongo creates the DB on first write.

Swagger: http://localhost:8084/swagger-ui.html · WebSocket: `ws://localhost:8084/ws`

### Web
```bash
cd web
cp .env.local.example .env.local
npm run dev
```
Open http://localhost:3000

### Mobile
```bash
cd mobile
cp .env.example .env
npm install
npx expo install react-dom   # if npm reports react / react-dom peer conflicts
npm start
```

Expo Metro uses port **8085** by default in this repo (8081 = place-service, 8084 = social-service). On a physical device, set `EXPO_PUBLIC_*_URL` to your Mac’s LAN IP (e.g. `http://192.168.1.3:8080`), not `localhost`.

## Auth flows

- **Email/password**: register → verify email → login → profile completion
- **Google Web**: `GET /oauth2/authorization/google` → callback → `/oauth/callback` on frontend
- **Google Mobile**: `POST /auth/oauth/google` with `{ "idToken": "..." }`

## Environment

Set `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `APP_FRONTEND_URL=http://localhost:3000` on backend.
Set `NEXT_PUBLIC_API_URL=http://localhost:8080`, `NEXT_PUBLIC_PLACE_API_URL=http://localhost:8081`, `NEXT_PUBLIC_TRIP_API_URL=http://localhost:8082`, `NEXT_PUBLIC_BOOKING_API_URL=http://localhost:8083`, and `NEXT_PUBLIC_SOCIAL_API_URL=http://localhost:8084` on web.
Set `EXPO_PUBLIC_*` URLs on mobile (use machine IP for physical devices).

## Module 2 — Place APIs (highlights)

| Endpoint | Description |
|----------|-------------|
| `GET /api/v1/places/search` | Dynamic filter (city + multi-category AND + radius + rating) |
| `GET /api/v1/categories/available?city=` | Categories available in a location |
| `GET /api/v1/places/{slug}` | Full detail + similar/nearby + reviews |
| `POST /api/v1/places/submit` | User-submitted place (PENDING) |
| `POST /api/v1/places/{id}/media` | Cloudinary upload (max 10) |
| `POST /api/v1/places/{id}/reviews` | Premium + visited users only |
| `PUT /api/v1/admin/places/{id}/moderate` | Approve/reject/verify |

## Module 3 — Trip Planner APIs (highlights)

| Endpoint | Description |
|----------|-------------|
| `POST /api/v1/trips` | Create trip (destination, dates, budget, preferences) |
| `POST /api/v1/trips/{id}/itinerary/generate` | AI itinerary + route optimization |
| `GET /api/v1/trips/{id}/budget` | Budget breakdown (hidden emergency buffer) |
| `GET /api/v1/trips/{id}/weather` | OpenWeather forecast + alerts |
| `GET /api/v1/trips/{id}/emergency` | Premium: nearby hospitals/police/etc. |
| `POST /api/v1/trips/{id}/duplicate` | Duplicate trip plan |
| `GET /api/v1/saved-members` | Reuse trip members across trips |

## Module 4 — Booking APIs (highlights)

| Endpoint | Description |
|----------|-------------|
| `POST /api/v1/partners/register` | Partner onboarding |
| `GET /api/v1/inventories/search` | Public marketplace search |
| `POST /api/v1/bookings/reserve` | Temporary hold (Redis lock, 15 min) |
| `POST /api/v1/bookings/{id}/confirm` | Confirm booking |
| `GET /api/v1/analytics` | Partner revenue & occupancy |
| `GET /api/v1/messages/rooms` | Partner ↔ Admin chat |
| WebSocket `/ws` | Live inventory & chat updates |

## Module 5 — Social & Admin APIs (highlights)

| Endpoint | Description |
|----------|-------------|
| `GET /api/v1/feed` | Cursor-paginated social feed |
| `GET /api/v1/feed/trending` | Trending posts (Redis cache) |
| `POST /api/v1/posts` | Create post with Cloudinary media |
| `POST /api/v1/posts/{id}/like` | Like / unlike, save, share |
| `POST /api/v1/reviews/verified` | Premium verified traveler reviews |
| `GET /api/v1/admin/analytics` | KPI dashboard data |
| `GET /api/v1/admin/moderation/queue` | Review moderation |
| `POST /api/v1/reports` | User content reports |
# ExploreNEXT
# ExploreNexT
# ExploreNEXT
