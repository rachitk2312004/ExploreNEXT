# ExploreNEXT — Database Guide

Each service owns its own schema (database-per-service). PostgreSQL is primary; social-service
additionally uses MongoDB for the high-write social graph (posts/likes/saves/comments/feeds).

## ER diagrams (core tables)

### auth-service (`explorenext_auth`)

```mermaid
erDiagram
  users ||--o{ user_roles : has
  roles ||--o{ user_roles : grants
  roles ||--o{ role_permissions : has
  permissions ||--o{ role_permissions : in
  users ||--o| user_profiles : owns
  user_profiles ||--o{ verification_documents : uploads
  users ||--o{ refresh_tokens : issues
  users ||--o{ sessions : opens
  users ||--o{ social_accounts : links
  users ||--o| subscriptions : subscribes
  users ||--o| partner_profiles : becomes
  users ||--o{ email_verification_tokens : verifies
  users ||--o{ password_reset_tokens : resets
```

### place-service (`explorenext_places`)

```mermaid
erDiagram
  categories ||--o{ place_categories : classifies
  places ||--o{ place_categories : tagged
  places ||--o{ place_media : has
  places ||--o| place_timings : has
  places ||--o| place_tickets : has
  places ||--o| place_restrictions : has
  places ||--o{ reviews : receives
  reviews ||--o{ review_comments : has
  reviews ||--o{ review_media : has
  places ||--o{ user_place_submissions : proposed_by
  places ||--o{ user_place_visits : visited
```

### trip-service (`explorenext_trips`)

```mermaid
erDiagram
  trips ||--o| trip_destinations : to
  trips ||--o{ trip_preferences : with
  trips ||--o{ trip_members : includes
  saved_trip_members ||--o{ trip_members : reused_as
  trips ||--o| trip_transport : uses
  trips ||--o{ itinerary_days : plans
  itinerary_days ||--o{ itinerary_places : visits
  trips ||--o{ trip_routes : routed
  trips ||--o| budget_estimations : budgeted
  trips ||--o{ trip_weather : forecasts
  trips ||--o{ emergency_locations : nearby
```

### booking-service (`explorenext_bookings`, finance subset)

```mermaid
erDiagram
  partners ||--o{ inventories : lists
  inventories ||--o{ inventory_availability : has
  bookings ||--o{ booking_items : contains
  finance_orders ||--o{ finance_payments : paid_by
  finance_payments ||--o{ finance_refunds : refunded_by
  finance_orders ||--o{ finance_settlements : settles
  partners ||--o| finance_wallets : holds
  finance_webhook_events }o--|| finance_payments : reconciles
```

### social-service (MongoDB collections + PG)

- **MongoDB**: `posts`, `likes`, `saves`, `comments`, `notifications`, `activity_feed`, `save_collections`.
- **PostgreSQL** (`explorenext_social`): `verified_reviews`, `moderation_logs`, `reports`, `admin_actions`, `analytics_snapshots`, `user_status`.

## Migrations (Flyway)

- Location: `src/main/resources/db/migration/V*.sql` per service. `validate-on-migrate` is on in prod.
- **Rule**: forward-only, additive, backward-compatible (expand/contract). Never edit an applied migration — add a new version.
- Phase 12 added `V*__performance_indexes.sql` (auth V5, place V3, trip V3) with `CREATE INDEX IF NOT EXISTS`. These are additive and blue/green-safe.

### Migration validation & rollback testing

```bash
# validate checksums without applying
mvn -q -pl auth-service flyway:validate

# dry-run against a throwaway DB (recommended in CI before prod apply)
docker run --rm -e POSTGRES_PASSWORD=x -p 5599:5432 postgres:16-alpine &
# point DB_* at :5599, run the service once so Flyway migrates, verify, tear down
```

Postgres has no native "down" migrations. Rollback strategy:
1. **Additive changes** (indexes, nullable columns, new tables) → safe; roll back the *app*, leave schema.
2. **Destructive changes** (drop/rename/not-null) → ship as expand→migrate data→contract across releases; keep a tested reverse script per destructive migration.
3. Always take a snapshot/backup immediately **before** applying a destructive migration.

## Backup & restore

```bash
# Logical backup (per database) — schedule daily, retain 30d, ship to object storage
pg_dump -h $DB_HOST -U $DB_USERNAME -Fc explorenext_auth > auth_$(date +%F).dump

# Restore
pg_restore -h $DB_HOST -U $DB_USERNAME -d explorenext_auth --clean --if-exists auth_YYYY-MM-DD.dump

# MongoDB (social)
mongodump  --uri "$MONGODB_URI" --archive=social_$(date +%F).gz --gzip
mongorestore --uri "$MONGODB_URI" --archive=social_YYYY-MM-DD.gz --gzip --drop
```

Managed DB (RDS/Cloud SQL): enable **PITR** (point-in-time recovery) + automated daily snapshots.
Test restores quarterly (see `docs/runbooks.md`).

## Index review (Phase 12)

Added the missing FK/lookup indexes flagged in the performance audit (auth token tables,
place review/media FKs, trip itinerary/route FKs). Mongo: `spring.data.mongodb.auto-index-creation:
true` now creates the declared `@Indexed`/`@CompoundIndex` (feed `status`+`createdAt`, unique
like/save constraints).

## Partitioning recommendations (future scale)

| Table | Strategy | Trigger |
|-------|----------|---------|
| `finance_payments`, `finance_settlements` | RANGE by `created_at` (monthly) | > ~50M rows |
| `sessions`, `refresh_tokens` | drop-partition expiry (RANGE by `expires_at`) instead of DELETE sweeps | high churn |
| social `posts`/`activity_feed` (Mongo) | sharded cluster, shard key `{userId, createdAt}` | write hotspots |
| `moderation_logs`, `analytics_snapshots` | RANGE by month, detach cold partitions to cheap storage | reporting growth |

Not required for launch scale; revisit against the SLOs in `docs/slo-sli.md`.
